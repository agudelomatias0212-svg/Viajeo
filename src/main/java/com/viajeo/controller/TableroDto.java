package com.viajeo.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.viajeo.controller.ViajeDto.Persona;

public final class TableroDto {

    private TableroDto() {
    }

    public record VueloHoy(String numeroVuelo, String aerolinea, String origen, String destino,
            LocalDateTime salidaLocal, LocalDateTime llegadaLocal, boolean saleHoy, boolean llegaHoy) {
    }

    public record PasajeroContacto(String nombre, String telefono, String contactoEmergNombre,
            String contactoEmergTelefono) {
    }

    /** Un viaje con vuelos que salen o llegan hoy (RF22). */
    public record ViajaHoy(Long viajeId, String destino, Persona cliente, List<PasajeroContacto> pasajeros,
            List<VueloHoy> vuelos, List<String> servicios) {
    }

    /** Un viaje confirmado al que el cliente todavía le debe (RF30). */
    public record SaldoPendiente(Long viajeId, String destino, Persona cliente, BigDecimal saldo,
            LocalDate fechaLimitePago, boolean vencido) {
    }
}
