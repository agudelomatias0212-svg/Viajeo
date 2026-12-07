package com.viajeo.controller;

import java.time.Instant;
import java.util.List;

/** Forma única de todas las respuestas de error de la API. */
public record ErrorResponse(String codigo, String mensaje, List<String> detalles, Instant fecha) {

    public static ErrorResponse de(String codigo, String mensaje, List<String> detalles) {
        return new ErrorResponse(codigo, mensaje, detalles == null ? List.of() : detalles, Instant.now());
    }
}
