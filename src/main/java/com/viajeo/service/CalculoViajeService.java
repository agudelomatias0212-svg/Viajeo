package com.viajeo.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.Abono;
import com.viajeo.models.Aeropuerto;
import com.viajeo.models.SegmentoVuelo;
import com.viajeo.models.Servicio;
import com.viajeo.models.Trayecto;
import com.viajeo.models.Viaje;
import com.viajeo.repository.AbonoRepository;
import com.viajeo.repository.AeropuertoRepository;
import com.viajeo.repository.SegmentoVueloRepository;
import com.viajeo.repository.ServicioRepository;
import com.viajeo.repository.TrayectoRepository;

// Valores del viaje que NO se guardan en la base de datos porque se pueden calcular (3FN):
// total, abonado, saldo, ganancia, fechas de inicio y fin, y el estado que se muestra.
@Service
public class CalculoViajeService {
    private final ServicioRepository servicioRepository;
    private final TrayectoRepository trayectoRepository;
    private final SegmentoVueloRepository segmentoRepository;
    private final AbonoRepository abonoRepository;
    private final AeropuertoRepository aeropuertoRepository;

    @Autowired
    public CalculoViajeService(ServicioRepository servicioRepository, TrayectoRepository trayectoRepository,
            SegmentoVueloRepository segmentoRepository, AbonoRepository abonoRepository,
            AeropuertoRepository aeropuertoRepository) {
        this.servicioRepository = servicioRepository;
        this.trayectoRepository = trayectoRepository;
        this.segmentoRepository = segmentoRepository;
        this.abonoRepository = abonoRepository;
        this.aeropuertoRepository = aeropuertoRepository;
    }

    // Total = cargo por asesoría + precio al cliente de cada servicio.
    public double total(Viaje viaje) {
        double total = viaje.getCargoAsesoria();
        for (Servicio servicio : servicioRepository.findByIdViaje(viaje.getId())) {
            total = total + servicio.getPrecioCliente();
        }
        return total;
    }

    public double abonado(Viaje viaje) {
        double abonado = 0;
        for (Abono abono : abonoRepository.findByIdViaje(viaje.getId())) {
            abonado = abonado + abono.getValor();
        }
        return abonado;
    }

    public double saldo(Viaje viaje) {
        return total(viaje) - abonado(viaje);
    }

    // Se usa el costo real si ya se conoce; si no, el cotizado.
    public double costoEfectivo(Servicio servicio) {
        return servicio.getCostoReal() != null ? servicio.getCostoReal() : servicio.getCostoCotizado();
    }

    // Ganancia = cargo por asesoría + (precio al cliente - costo) de cada servicio.
    public double ganancia(Viaje viaje) {
        double ganancia = viaje.getCargoAsesoria();
        for (Servicio servicio : servicioRepository.findByIdViaje(viaje.getId())) {
            ganancia = ganancia + servicio.getPrecioCliente() - costoEfectivo(servicio);
        }
        return ganancia;
    }

    // Los vuelos se guardan en la hora local de su aeropuerto. Para comparar fechas
    // entre ciudades distintas, todo se convierte a la hora de Colombia.
    public LocalDateTime enHoraDeColombia(LocalDateTime horaLocal, String codigoAeropuerto) {
        Optional<Aeropuerto> aeropuerto = aeropuertoRepository.findById(codigoAeropuerto);
        if (aeropuerto.isEmpty()) {
            return horaLocal;
        }
        return horaLocal.atZone(ZoneId.of(aeropuerto.get().getZonaHoraria()))
                .withZoneSameInstant(ZoneId.of("America/Bogota"))
                .toLocalDateTime();
    }

    // Todas las fechas del viaje: salidas y llegadas de vuelos, y fechas de los demás servicios.
    private List<LocalDateTime> fechas(Viaje viaje) {
        List<LocalDateTime> fechas = new ArrayList<>();
        for (Servicio servicio : servicioRepository.findByIdViaje(viaje.getId())) {
            for (Trayecto trayecto : trayectoRepository.findByIdServicio(servicio.getId())) {
                for (SegmentoVuelo segmento : segmentoRepository.findByIdTrayecto(trayecto.getId())) {
                    fechas.add(enHoraDeColombia(segmento.getSalida(), segmento.getOrigen()));
                    fechas.add(enHoraDeColombia(segmento.getLlegada(), segmento.getDestino()));
                }
            }
            if (servicio.getFechaInicio() != null) {
                fechas.add(servicio.getFechaInicio());
            }
            if (servicio.getFechaFin() != null) {
                fechas.add(servicio.getFechaFin());
            }
        }
        return fechas;
    }

    // La fecha más temprana del viaje (null si todavía no tiene fechas).
    public LocalDateTime inicio(Viaje viaje) {
        LocalDateTime inicio = null;
        for (LocalDateTime fecha : fechas(viaje)) {
            if (inicio == null || fecha.isBefore(inicio)) {
                inicio = fecha;
            }
        }
        return inicio;
    }

    // La fecha más tardía del viaje (null si todavía no tiene fechas).
    public LocalDateTime fin(Viaje viaje) {
        LocalDateTime fin = null;
        for (LocalDateTime fecha : fechas(viaje)) {
            if (fin == null || fecha.isAfter(fin)) {
                fin = fecha;
            }
        }
        return fin;
    }

    // "En curso" y "finalizado" no se guardan: se deducen de las fechas.
    public String estadoMostrado(Viaje viaje) {
        if (!viaje.getEstado().equals("CONFIRMADO")) {
            return viaje.getEstado();
        }
        LocalDateTime ahora = Utilidades.ahora();
        LocalDateTime inicio = inicio(viaje);
        LocalDateTime fin = fin(viaje);
        if (fin != null && fin.isBefore(ahora)) {
            return "FINALIZADO";
        }
        if (inicio != null && !inicio.isAfter(ahora)) {
            return "EN_CURSO";
        }
        return "CONFIRMADO";
    }

    // Resumen que se muestra en el detalle del viaje.
    public Map<String, Object> resumen(Viaje viaje) {
        double total = total(viaje);
        double abonado = abonado(viaje);
        List<String> alertas = new ArrayList<>();
        for (Servicio servicio : servicioRepository.findByIdViaje(viaje.getId())) {
            double diferencia = servicio.getPrecioCliente() - costoEfectivo(servicio);
            if (diferencia < 0) {
                alertas.add("El servicio \"" + servicio.getDescripcion()
                        + "\" cuesta más de lo que se le cobra al cliente (" + Utilidades.pesos(diferencia) + ")");
            }
        }
        Map<String, Object> resumen = new LinkedHashMap<>();
        resumen.put("idViaje", viaje.getId());
        resumen.put("total", total);
        resumen.put("abonado", abonado);
        resumen.put("saldo", total - abonado);
        resumen.put("ganancia", ganancia(viaje));
        resumen.put("estadoMostrado", estadoMostrado(viaje));
        resumen.put("inicio", inicio(viaje));
        resumen.put("fin", fin(viaje));
        resumen.put("alertas", alertas);
        return resumen;
    }
}
