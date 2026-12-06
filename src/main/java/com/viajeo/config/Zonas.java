package com.viajeo.config;

import java.time.ZoneId;

/** Zona horaria de la agencia: "hoy" y las fechas sin zona se interpretan en hora de Bogotá. */
public final class Zonas {

    public static final ZoneId BOGOTA = ZoneId.of("America/Bogota");

    private Zonas() {
    }
}
