package com.viajeo.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.viajeo.config.Zonas;
import com.viajeo.dto.ViajeDto.Resumen;
import com.viajeo.models.SegmentoVuelo;
import com.viajeo.models.Servicio;
import com.viajeo.models.Trayecto;
import com.viajeo.models.Viaje;
import com.viajeo.models.enums.EstadoViaje;
import com.viajeo.models.enums.TipoServicio;
import com.viajeo.models.enums.TipoTrayecto;
import com.viajeo.repository.AbonoRepository;

/**
 * Único lugar donde se calculan los valores del viaje que NO se guardan (3FN):
 * total, abonado, saldo, ganancia, fechas y estado mostrado.
 */
@Service
public class CalculoViajeService {

    private final AbonoRepository abonoRepo;
    private final Clock reloj;

    public CalculoViajeService(AbonoRepository abonoRepo, Clock reloj) {
        this.abonoRepo = abonoRepo;
        this.reloj = reloj;
    }

    /** Suma del precio al cliente de todos los servicios + cargo por asesoría. */
    public BigDecimal total(Viaje viaje) {
        BigDecimal total = viaje.getCargoAsesoria();
        for (Servicio s : viaje.getServicios()) {
            total = total.add(s.getPrecioCliente());
        }
        return dinero(total);
    }

    public BigDecimal abonado(Viaje viaje) {
        return dinero(abonoRepo.sumarPorViaje(viaje.getId()));
    }

    public BigDecimal saldo(Viaje viaje) {
        return total(viaje).subtract(abonado(viaje));
    }

    /** Costo real si existe; si no, el cotizado. */
    public BigDecimal costoEfectivo(Servicio s) {
        return s.getCostoReal() != null ? s.getCostoReal() : s.getCostoCotizado();
    }

    /** Cargo por asesoría + suma de (precio al cliente - costo efectivo) de cada servicio. */
    public BigDecimal ganancia(Viaje viaje) {
        BigDecimal ganancia = viaje.getCargoAsesoria();
        for (Servicio s : viaje.getServicios()) {
            ganancia = ganancia.add(s.getPrecioCliente().subtract(costoEfectivo(s)));
        }
        return dinero(ganancia);
    }

    /** La fecha más temprana entre salidas de vuelos y fechas de servicios. */
    public Optional<Instant> inicio(Viaje viaje) {
        return momentos(viaje).stream().min(Instant::compareTo);
    }

    /** La fecha más tardía entre llegadas de vuelos y fechas de servicios. */
    public Optional<Instant> fin(Viaje viaje) {
        return momentos(viaje).stream().max(Instant::compareTo);
    }

    private List<Instant> momentos(Viaje viaje) {
        List<Instant> momentos = new ArrayList<>();
        for (Servicio s : viaje.getServicios()) {
            for (Trayecto t : s.getTrayectos()) {
                for (SegmentoVuelo seg : t.getSegmentos()) {
                    momentos.add(seg.getSalidaUtc());
                    momentos.add(seg.getLlegadaUtc());
                }
            }
            // Las fechas de hotel, traslado, etc. se interpretan en hora de Bogotá.
            if (s.getFechaInicio() != null) {
                momentos.add(s.getFechaInicio().atZone(Zonas.BOGOTA).toInstant());
            }
            if (s.getFechaFin() != null) {
                momentos.add(s.getFechaFin().atZone(Zonas.BOGOTA).toInstant());
            }
        }
        return momentos;
    }

    /** "En curso" y "finalizado" se deducen de las fechas; no son estados guardados. */
    public String estadoMostrado(Viaje viaje) {
        if (viaje.getEstado() != EstadoViaje.CONFIRMADO) {
            return viaje.getEstado().name();
        }
        Instant ahora = reloj.instant();
        Optional<Instant> inicio = inicio(viaje);
        Optional<Instant> fin = fin(viaje);
        if (fin.isPresent() && fin.get().isBefore(ahora)) {
            return "FINALIZADO";
        }
        if (inicio.isPresent() && !inicio.get().isAfter(ahora)) {
            return "EN_CURSO";
        }
        return "CONFIRMADO";
    }

    public Resumen resumen(Viaje viaje) {
        BigDecimal total = total(viaje);
        BigDecimal abonado = abonado(viaje);
        boolean tieneVuelos = false;
        boolean tieneRegreso = false;
        boolean todosConCostoReal = !viaje.getServicios().isEmpty();
        List<String> alertas = new ArrayList<>();
        for (Servicio s : viaje.getServicios()) {
            if (s.getCostoReal() == null) {
                todosConCostoReal = false;
            }
            if (s.getTipo() == TipoServicio.VUELO && !s.getTrayectos().isEmpty()) {
                tieneVuelos = true;
                tieneRegreso |= s.getTrayectos().stream().anyMatch(t -> t.getTipo() == TipoTrayecto.REGRESO);
            }
            BigDecimal diferencia = s.getPrecioCliente().subtract(costoEfectivo(s));
            if (diferencia.signum() < 0) { // RN7
                alertas.add("El servicio \"" + s.getDescripcion() + "\" cuesta más de lo que se le cobra al cliente ("
                        + pesos(diferencia) + ")");
            }
        }
        return new Resumen(total, abonado, total.subtract(abonado), ganancia(viaje), todosConCostoReal,
                estadoMostrado(viaje),
                inicio(viaje).map(i -> LocalDateTime.ofInstant(i, Zonas.BOGOTA)).orElse(null),
                fin(viaje).map(i -> LocalDateTime.ofInstant(i, Zonas.BOGOTA)).orElse(null),
                tieneVuelos && !tieneRegreso, alertas);
    }

    private static BigDecimal dinero(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    /** Formato de pesos colombianos: $1.200.000 */
    public static String pesos(BigDecimal valor) {
        DecimalFormat formato = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(new Locale("es", "CO")));
        return (valor.signum() < 0 ? "-$" : "$") + formato.format(valor.abs());
    }
}
