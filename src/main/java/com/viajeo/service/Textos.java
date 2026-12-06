package com.viajeo.service;

import com.viajeo.exception.ApiException;

/** Limpieza de textos que llegan de la API. */
public final class Textos {

    private Textos() {
    }

    /** Quita espacios; si queda vacío devuelve null. */
    public static String limpiar(String texto) {
        if (texto == null) {
            return null;
        }
        String limpio = texto.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    /**
     * Deja el teléfono en formato internacional: quita espacios, guiones, puntos y paréntesis;
     * si tiene 10 dígitos y empieza por 3 (celular colombiano) le antepone +57.
     * Debe quedar como "+" seguido de 8 a 15 dígitos.
     */
    public static String normalizarTelefono(String telefono, String campo) {
        String limpio = limpiar(telefono);
        if (limpio == null) {
            return null;
        }
        limpio = limpio.replaceAll("[\\s\\-().]", "");
        if (limpio.matches("3\\d{9}")) {
            limpio = "+57" + limpio;
        } else if (limpio.matches("573\\d{9}")) {
            limpio = "+" + limpio;
        }
        if (!limpio.matches("\\+\\d{8,15}")) {
            throw ApiException.solicitudInvalida("TELEFONO_INVALIDO",
                    campo + ": debe ser un celular colombiano de 10 dígitos o un número internacional con +");
        }
        return limpio;
    }
}
