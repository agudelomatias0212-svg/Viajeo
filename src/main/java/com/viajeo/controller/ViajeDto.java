package com.viajeo.controller;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.viajeo.controller.PasajeroDto.PasajeroResponse;
import com.viajeo.controller.ServicioDto.ServicioResponse;
import com.viajeo.controller.TareaDto.TareaResponse;
import com.viajeo.models.enums.EstadoViaje;
import com.viajeo.models.enums.TipoVenta;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public final class ViajeDto {

    private ViajeDto() {
    }

    public record ViajeRequest(
            @NotNull Long clienteId,
            @NotEmpty(message = "debe tener al menos un pasajero") List<Long> pasajeroIds,
            @NotNull TipoVenta tipoVenta,
            @NotBlank @Size(max = 120) String destino,
            LocalDate fechaLimitePago,
            @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal cargoAsesoria,
            @Size(max = 500) String urlCarpetaDrive,
            String observaciones,
            Long asesorId) {
    }

    public record ViajeUpdateRequest(
            @NotNull TipoVenta tipoVenta,
            @NotBlank @Size(max = 120) String destino,
            LocalDate fechaLimitePago,
            @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal cargoAsesoria,
            @Size(max = 500) String urlCarpetaDrive,
            String observaciones,
            Long asesorId) {
    }

    public record PasajerosRequest(
            @NotEmpty(message = "debe quedar al menos un pasajero") List<Long> pasajeroIds) {
    }

    /** Valores calculados del viaje: nada de esto se guarda en la base de datos. */
    public record Resumen(BigDecimal total, BigDecimal abonado, BigDecimal saldo, BigDecimal ganancia,
            boolean gananciaReal, String estadoMostrado, LocalDateTime fechaInicio, LocalDateTime fechaFin,
            boolean soloIda, List<String> alertas) {
    }

    public record Persona(Long id, String nombre, String telefono) {
    }

    /** Fila de la lista de viajes. */
    public record ViajeItem(Long id, String destino, TipoVenta tipoVenta, EstadoViaje estado, String estadoMostrado,
            Persona cliente, Persona asesor, BigDecimal total, BigDecimal saldo, LocalDateTime fechaInicio,
            LocalDate fechaLimitePago) {
    }

    public record ViajeDetalle(Long id, EstadoViaje estado, TipoVenta tipoVenta, String destino, Persona cliente,
            Persona asesor, LocalDate fechaLimitePago, BigDecimal cargoAsesoria, String urlCarpetaDrive,
            String observaciones, Instant fechaCreacion, Instant fechaConfirmacion, Instant fechaCancelacion,
            List<PasajeroResponse> pasajeros, List<ServicioResponse> servicios, Resumen resumen) {
    }

    public record ConfirmacionResponse(ViajeDetalle viaje, List<TareaResponse> tareasCreadas) {
    }
}
