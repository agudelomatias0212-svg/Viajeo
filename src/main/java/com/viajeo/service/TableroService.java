package com.viajeo.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.viajeo.config.Zonas;
import com.viajeo.dto.TableroDto.PasajeroContacto;
import com.viajeo.dto.TableroDto.SaldoPendiente;
import com.viajeo.dto.TableroDto.ViajaHoy;
import com.viajeo.dto.TableroDto.VueloHoy;
import com.viajeo.dto.ViajeDto.ViajeItem;
import com.viajeo.exception.ApiException;
import com.viajeo.models.SegmentoVuelo;
import com.viajeo.models.Viaje;
import com.viajeo.models.enums.EstadoViaje;
import com.viajeo.repository.SegmentoVueloRepository;
import com.viajeo.repository.ViajeRepository;

/** Tablero: reemplaza el Trello de la agencia (quién viaja hoy, próximos viajes y saldos). */
@Service
public class TableroService {

    private final SegmentoVueloRepository segmentoRepo;
    private final ViajeRepository viajeRepo;
    private final ViajeService viajeService;
    private final CalculoViajeService calculo;
    private final Clock reloj;

    public TableroService(SegmentoVueloRepository segmentoRepo, ViajeRepository viajeRepo, ViajeService viajeService,
            CalculoViajeService calculo, Clock reloj) {
        this.segmentoRepo = segmentoRepo;
        this.viajeRepo = viajeRepo;
        this.viajeService = viajeService;
        this.calculo = calculo;
        this.reloj = reloj;
    }

    /** Vuelos de viajes confirmados que salen o llegan hoy (hora de Bogotá), agrupados por viaje (RF22). */
    @Transactional(readOnly = true)
    public List<ViajaHoy> viajanHoy() {
        LocalDate hoy = LocalDate.now(reloj.withZone(Zonas.BOGOTA));
        Instant desde = hoy.atStartOfDay(Zonas.BOGOTA).toInstant();
        Instant hasta = hoy.plusDays(1).atStartOfDay(Zonas.BOGOTA).toInstant().minusMillis(1);

        Set<SegmentoVuelo> segmentos = new LinkedHashSet<>(segmentoRepo.findBySalidaUtcBetween(desde, hasta));
        segmentos.addAll(segmentoRepo.findByLlegadaUtcBetween(desde, hasta));

        Map<Viaje, List<SegmentoVuelo>> porViaje = new LinkedHashMap<>();
        segmentos.stream()
                .sorted(Comparator.comparing(SegmentoVuelo::getSalidaUtc))
                .forEach(s -> {
                    Viaje viaje = s.getTrayecto().getServicio().getViaje();
                    if (viaje.getEstado() == EstadoViaje.CONFIRMADO) {
                        porViaje.computeIfAbsent(viaje, v -> new ArrayList<>()).add(s);
                    }
                });

        List<ViajaHoy> resultado = new ArrayList<>();
        porViaje.forEach((viaje, vuelos) -> resultado.add(new ViajaHoy(
                viaje.getId(), viaje.getDestino(), viajeService.persona(viaje.getCliente()),
                viaje.getPasajeros().stream()
                        .map(p -> new PasajeroContacto(p.getNombres() + " " + p.getApellidos(), p.getTelefono(),
                                p.getContactoEmergNombre(), p.getContactoEmergTelefono()))
                        .toList(),
                vuelos.stream().map(s -> vueloHoy(s, desde, hasta)).toList(),
                viaje.getServicios().stream().map(s -> s.getTipo() + ": " + s.getDescripcion()).toList())));
        return resultado;
    }

    private VueloHoy vueloHoy(SegmentoVuelo s, Instant desde, Instant hasta) {
        return new VueloHoy(s.getNumeroVuelo(), s.getAerolinea().getNombre(),
                s.getOrigen().getCodigoIata(), s.getDestino().getCodigoIata(),
                LocalDateTime.ofInstant(s.getSalidaUtc(), ZoneId.of(s.getOrigen().getZonaHoraria())),
                LocalDateTime.ofInstant(s.getLlegadaUtc(), ZoneId.of(s.getDestino().getZonaHoraria())),
                !s.getSalidaUtc().isBefore(desde) && !s.getSalidaUtc().isAfter(hasta),
                !s.getLlegadaUtc().isBefore(desde) && !s.getLlegadaUtc().isAfter(hasta));
    }

    /** Viajes confirmados que empiezan entre hoy y hoy + N días (RF23). */
    @Transactional(readOnly = true)
    public List<ViajeItem> proximos(int dias) {
        if (dias < 1 || dias > 365) {
            throw ApiException.solicitudInvalida("PARAMETRO_INVALIDO", "dias debe estar entre 1 y 365");
        }
        LocalDate hoy = LocalDate.now(reloj.withZone(Zonas.BOGOTA));
        Instant desde = hoy.atStartOfDay(Zonas.BOGOTA).toInstant();
        Instant hasta = hoy.plusDays(dias + 1L).atStartOfDay(Zonas.BOGOTA).toInstant();
        record ConInicio(Viaje viaje, Instant inicio) {
        }
        return viajeRepo.findByEstado(EstadoViaje.CONFIRMADO).stream()
                .map(v -> new ConInicio(v, calculo.inicio(v).orElse(null)))
                .filter(c -> c.inicio() != null && !c.inicio().isBefore(desde) && c.inicio().isBefore(hasta))
                .sorted(Comparator.comparing(ConInicio::inicio))
                .map(c -> viajeService.item(c.viaje()))
                .toList();
    }

    /** Viajes confirmados con saldo, los de fecha límite más cercana primero (RF30). */
    @Transactional(readOnly = true)
    public List<SaldoPendiente> saldosPendientes() {
        LocalDate hoy = LocalDate.now(reloj.withZone(Zonas.BOGOTA));
        List<SaldoPendiente> saldos = new ArrayList<>();
        for (Viaje viaje : viajeRepo.findByEstado(EstadoViaje.CONFIRMADO)) {
            BigDecimal saldo = calculo.saldo(viaje);
            if (saldo.signum() > 0) {
                LocalDate limite = viaje.getFechaLimitePago();
                saldos.add(new SaldoPendiente(viaje.getId(), viaje.getDestino(),
                        viajeService.persona(viaje.getCliente()), saldo, limite,
                        limite != null && limite.isBefore(hoy)));
            }
        }
        saldos.sort(Comparator.comparing(s -> Optional.ofNullable(s.fechaLimitePago()).orElse(LocalDate.MAX)));
        return saldos;
    }
}
