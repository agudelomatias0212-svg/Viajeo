package com.viajeo.controller;

import java.time.Instant;

import com.viajeo.models.enums.Rol;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Objetos de entrada y salida de registro y login. */
public final class AuthDto {

    private AuthDto() {
    }

    /** No tiene campo "rol": aunque el cliente lo envíe, se ignora. */
    public record RegistroRequest(
            @NotBlank @Size(max = 80) String nombres,
            @NotBlank @Size(max = 80) String apellidos,
            @NotBlank @Email @Size(max = 120) String email,
            @NotBlank @Size(min = 8, max = 100, message = "debe tener entre 8 y 100 caracteres") String contrasena) {
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String contrasena) {
    }

    public record LoginResponse(String token, Instant vence, Long usuarioId, String nombre, Rol rol) {
    }
}
