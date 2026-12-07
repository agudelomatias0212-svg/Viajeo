package com.viajeo.controller;

import java.time.Instant;

import com.viajeo.models.Usuario;
import com.viajeo.models.enums.Rol;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class UsuarioDto {

    private UsuarioDto() {
    }

    /** Datos de un usuario. Nunca incluye la contraseña. */
    public record UsuarioResponse(Long id, String nombres, String apellidos, String email, Rol rol,
            boolean activo, Instant fechaCreacion) {

        public static UsuarioResponse de(Usuario u) {
            return new UsuarioResponse(u.getId(), u.getNombres(), u.getApellidos(), u.getEmail(), u.getRol(),
                    u.isActivo(), u.getFechaCreacion());
        }
    }

    public record CambioRolRequest(@NotNull Rol rol) {
    }

    public record CambioContrasenaRequest(
            @NotBlank String contrasenaActual,
            @NotBlank @Size(min = 8, max = 100, message = "debe tener entre 8 y 100 caracteres") String contrasenaNueva) {
    }
}
