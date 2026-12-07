package com.viajeo.controller;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.viajeo.models.Abono;
import com.viajeo.models.enums.MedioPago;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class AbonoDto {

    private AbonoDto() {
    }

    public record AbonoRequest(
            @NotNull LocalDate fecha,
            @NotNull @Positive(message = "debe ser mayor que 0") @Digits(integer = 10, fraction = 2) BigDecimal valor,
            @NotNull MedioPago medioPago,
            @Size(max = 60) String referencia) {
    }

    public record AbonoResponse(Long id, Long viajeId, LocalDate fecha, BigDecimal valor, MedioPago medioPago,
            String referencia, String registradoPor, Instant fechaRegistro) {

        public static AbonoResponse de(Abono a) {
            return new AbonoResponse(a.getId(), a.getViaje().getId(), a.getFecha(), a.getValor(), a.getMedioPago(),
                    a.getReferencia(), a.getUsuario().getNombres() + " " + a.getUsuario().getApellidos(),
                    a.getFechaRegistro());
        }
    }

    public record AbonosViaje(List<AbonoResponse> abonos, BigDecimal total, BigDecimal abonado, BigDecimal saldo) {
    }
}
