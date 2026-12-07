package com.viajeo.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

// Métodos de ayuda que usan varios services: la hora actual y las validaciones repetidas.
public class Utilidades {

    // "Ahora" siempre en hora de Colombia, sin importar dónde corra el servidor.
    public static LocalDateTime ahora() {
        return LocalDateTime.now(ZoneId.of("America/Bogota")).withNano(0);
    }

    public static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }

    // Si el dato falta, se lanza un error con el mensaje que verá el usuario.
    public static void requerido(Object valor, String campo) {
        if (valor == null || (valor instanceof String && ((String) valor).isBlank())) {
            throw new IllegalArgumentException("Falta el campo " + campo);
        }
    }

    // Reemplaza a una lista cerrada de valores: el texto debe ser una de las opciones.
    public static void opcion(String valor, String campo, List<String> opciones) {
        if (valor == null || !opciones.contains(valor)) {
            throw new IllegalArgumentException("El campo " + campo + " debe ser uno de " + opciones);
        }
    }

    public static void noNegativo(Double valor, String campo) {
        if (valor == null || valor < 0) {
            throw new IllegalArgumentException("El campo " + campo + " es obligatorio y no puede ser negativo");
        }
    }

    // Formato de pesos colombianos: $1.200.000
    public static String pesos(double valor) {
        String numero = String.format(Locale.US, "%,.0f", Math.abs(valor)).replace(",", ".");
        return (valor < 0 ? "-$" : "$") + numero;
    }
}
