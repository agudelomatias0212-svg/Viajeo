package com.viajeo.controller;

import java.time.Instant;

import com.viajeo.models.AutorizacionDatos;
import com.viajeo.models.Cliente;
import com.viajeo.models.enums.CanalAutorizacion;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ClienteDto {

    private ClienteDto() {
    }

    /** Soporte de la autorización de tratamiento de datos (RN2). */
    public record AutorizacionRequest(
            @NotNull Boolean aceptada,
            @NotNull CanalAutorizacion canal,
            @NotBlank @Size(max = 20) String versionPolitica) {
    }

    /** Registro de un cliente: siempre llega con su autorización. */
    public record ClienteRequest(
            @NotBlank @Size(max = 80) String nombres,
            @NotBlank @Size(max = 80) String apellidos,
            @NotBlank @Size(max = 25) String telefono,
            @Email @Size(max = 120) String email,
            @Size(max = 120) String contactoEmergNombre,
            @Size(max = 25) String contactoEmergTelefono,
            String preferencias,
            @NotNull @Valid AutorizacionRequest autorizacion) {
    }

    public record ClienteUpdateRequest(
            @NotBlank @Size(max = 80) String nombres,
            @NotBlank @Size(max = 80) String apellidos,
            @NotBlank @Size(max = 25) String telefono,
            @Email @Size(max = 120) String email,
            @Size(max = 120) String contactoEmergNombre,
            @Size(max = 25) String contactoEmergTelefono,
            String preferencias) {
    }

    public record AutorizacionResponse(Long id, Instant fechaHora, CanalAutorizacion canal, String versionPolitica,
            String registradaPor) {

        public static AutorizacionResponse de(AutorizacionDatos a) {
            return new AutorizacionResponse(a.getId(), a.getFechaHora(), a.getCanal(), a.getVersionPolitica(),
                    a.getUsuario().getNombres() + " " + a.getUsuario().getApellidos());
        }
    }

    public record ClienteResponse(Long id, String nombres, String apellidos, String telefono, String email,
            String contactoEmergNombre, String contactoEmergTelefono, String preferencias, Instant fechaCreacion,
            AutorizacionResponse ultimaAutorizacion) {

        public static ClienteResponse de(Cliente c, AutorizacionDatos ultima) {
            return new ClienteResponse(c.getId(), c.getNombres(), c.getApellidos(), c.getTelefono(), c.getEmail(),
                    c.getContactoEmergNombre(), c.getContactoEmergTelefono(), c.getPreferencias(), c.getFechaCreacion(),
                    ultima == null ? null : AutorizacionResponse.de(ultima));
        }
    }
}
