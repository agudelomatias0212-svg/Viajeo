package com.viajeo.controller;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import com.viajeo.models.SegmentoVuelo;
import com.viajeo.models.Servicio;
import com.viajeo.models.Trayecto;
import com.viajeo.models.enums.TipoServicio;
import com.viajeo.models.enums.TipoTrayecto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Servicios de un viaje y, para los vuelos, sus trayectos y segmentos. */
public final class ServicioDto {

    private ServicioDto() {
    }

    public record ServicioRequest(
            @NotNull TipoServicio tipo,
            @NotBlank @Size(max = 255) String descripcion,
            @Size(max = 30) String codigoReserva,
            Long proveedorId,
            LocalDateTime fechaInicio,
            LocalDateTime fechaFin,
            @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal precioCliente,
            @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal costoCotizado,
            @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal costoReal) {
    }

    /** costoReal en null lo borra (la ganancia vuelve a ser estimada). */
    public record CostoRealRequest(@PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal costoReal) {
    }

    /** Un vuelo, con las horas como aparecen en el tiquete (hora local de cada aeropuerto). */
    public record SegmentoRequest(
            @NotNull Long aerolineaId,
            @NotBlank @Size(max = 10) String numeroVuelo,
            @NotBlank @Pattern(regexp = "^[A-Za-z]{3}$", message = "debe ser un código de 3 letras") String origen,
            @NotBlank @Pattern(regexp = "^[A-Za-z]{3}$", message = "debe ser un código de 3 letras") String destino,
            @NotNull LocalDateTime salidaLocal,
            @NotNull LocalDateTime llegadaLocal) {
    }

    /** Un trayecto completo con sus segmentos en orden (si hay conexión, varios). */
    public record TrayectoRequest(
            @NotNull TipoTrayecto tipo,
            Integer orden,
            @NotEmpty @Valid List<SegmentoRequest> segmentos) {
    }

    public record SegmentoResponse(Long id, int orden, Long aerolineaId, String aerolinea, String numeroVuelo,
            String origen, String destino, LocalDateTime salidaLocal, LocalDateTime llegadaLocal,
            Instant salidaUtc, Instant llegadaUtc) {

        public static SegmentoResponse de(SegmentoVuelo s) {
            return new SegmentoResponse(s.getId(), s.getOrden(), s.getAerolinea().getId(), s.getAerolinea().getNombre(),
                    s.getNumeroVuelo(), s.getOrigen().getCodigoIata(), s.getDestino().getCodigoIata(),
                    LocalDateTime.ofInstant(s.getSalidaUtc(), ZoneId.of(s.getOrigen().getZonaHoraria())),
                    LocalDateTime.ofInstant(s.getLlegadaUtc(), ZoneId.of(s.getDestino().getZonaHoraria())),
                    s.getSalidaUtc(), s.getLlegadaUtc());
        }
    }

    public record TrayectoResponse(Long id, Long servicioId, TipoTrayecto tipo, int orden, List<SegmentoResponse> segmentos) {

        public static TrayectoResponse de(Trayecto t) {
            return new TrayectoResponse(t.getId(), t.getServicio().getId(), t.getTipo(), t.getOrden(),
                    t.getSegmentos().stream().map(SegmentoResponse::de).toList());
        }
    }

    public record ServicioResponse(Long id, Long viajeId, TipoServicio tipo, String descripcion, String codigoReserva,
            Long proveedorId, String proveedor, LocalDateTime fechaInicio, LocalDateTime fechaFin,
            BigDecimal precioCliente, BigDecimal costoCotizado, BigDecimal costoReal, List<TrayectoResponse> trayectos) {

        public static ServicioResponse de(Servicio s) {
            return new ServicioResponse(s.getId(), s.getViaje().getId(), s.getTipo(), s.getDescripcion(),
                    s.getCodigoReserva(),
                    s.getProveedor() == null ? null : s.getProveedor().getId(),
                    s.getProveedor() == null ? null : s.getProveedor().getNombre(),
                    s.getFechaInicio(), s.getFechaFin(), s.getPrecioCliente(), s.getCostoCotizado(), s.getCostoReal(),
                    s.getTrayectos().stream().map(TrayectoResponse::de).toList());
        }
    }
}
