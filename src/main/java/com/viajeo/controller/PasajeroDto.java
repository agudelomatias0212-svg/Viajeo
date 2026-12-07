package com.viajeo.controller;

import java.time.LocalDate;

import com.viajeo.models.Pasajero;
import com.viajeo.models.enums.TipoDocumento;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public final class PasajeroDto {

    private PasajeroDto() {
    }

    public record PasajeroRequest(
            Long clienteId,
            @NotBlank @Size(max = 80) String nombres,
            @NotBlank @Size(max = 80) String apellidos,
            @NotNull TipoDocumento tipoDocumento,
            @NotBlank @Size(max = 30) String numeroDocumento,
            @NotNull @PastOrPresent(message = "no puede ser una fecha futura") LocalDate fechaNacimiento,
            @Size(max = 25) String telefono,
            @Size(max = 120) String contactoEmergNombre,
            @Size(max = 25) String contactoEmergTelefono) {
    }

    public record PasajeroResponse(Long id, Long clienteId, String nombres, String apellidos,
            TipoDocumento tipoDocumento, String numeroDocumento, LocalDate fechaNacimiento, String telefono,
            String contactoEmergNombre, String contactoEmergTelefono) {

        public static PasajeroResponse de(Pasajero p) {
            return new PasajeroResponse(p.getId(), p.getCliente() == null ? null : p.getCliente().getId(),
                    p.getNombres(), p.getApellidos(), p.getTipoDocumento(), p.getNumeroDocumento(),
                    p.getFechaNacimiento(), p.getTelefono(), p.getContactoEmergNombre(), p.getContactoEmergTelefono());
        }
    }
}
