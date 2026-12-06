package com.viajeo.exception;

import java.util.List;

import org.springframework.http.HttpStatus;

/**
 * Error de la API con su código HTTP. Los services la lanzan y
 * GlobalExceptionHandler la convierte en la respuesta JSON.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String codigo;
    private final List<String> detalles;

    public ApiException(HttpStatus status, String codigo, String mensaje, List<String> detalles) {
        super(mensaje);
        this.status = status;
        this.codigo = codigo;
        this.detalles = detalles == null ? List.of() : detalles;
    }

    /** 400: datos mal formados. */
    public static ApiException solicitudInvalida(String codigo, String mensaje) {
        return new ApiException(HttpStatus.BAD_REQUEST, codigo, mensaje, null);
    }

    /** 401: sin token, token vencido o credenciales inválidas. */
    public static ApiException noAutenticado(String codigo, String mensaje) {
        return new ApiException(HttpStatus.UNAUTHORIZED, codigo, mensaje, null);
    }

    /** 403: autenticado pero sin permiso. */
    public static ApiException prohibido(String codigo, String mensaje) {
        return new ApiException(HttpStatus.FORBIDDEN, codigo, mensaje, null);
    }

    /** 404: el recurso no existe. */
    public static ApiException noEncontrado(String mensaje) {
        return new ApiException(HttpStatus.NOT_FOUND, "NO_ENCONTRADO", mensaje, null);
    }

    /** 409: duplicado. */
    public static ApiException conflicto(String codigo, String mensaje) {
        return new ApiException(HttpStatus.CONFLICT, codigo, mensaje, null);
    }

    /** 422: rompe una regla de negocio. */
    public static ApiException regla(String codigo, String mensaje) {
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, codigo, mensaje, null);
    }

    /** 422 con la lista de todo lo que falta. */
    public static ApiException regla(String codigo, String mensaje, List<String> detalles) {
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, codigo, mensaje, detalles);
    }

    public HttpStatus getStatus() { return status; }
    public String getCodigo() { return codigo; }
    public List<String> getDetalles() { return detalles; }
}
