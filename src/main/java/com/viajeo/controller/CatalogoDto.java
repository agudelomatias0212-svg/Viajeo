package com.viajeo.controller;

import com.viajeo.models.Aerolinea;
import com.viajeo.models.Aeropuerto;
import com.viajeo.models.Proveedor;
import com.viajeo.models.ReglaTarea;
import com.viajeo.models.enums.TipoProveedor;
import com.viajeo.models.enums.TipoTarea;
import com.viajeo.models.enums.UnidadTiempo;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Aerolíneas, aeropuertos, proveedores y reglas de tareas. */
public final class CatalogoDto {

    private CatalogoDto() {
    }

    public record AerolineaRequest(
            @NotBlank @Size(max = 80) String nombre,
            @Pattern(regexp = "^[A-Za-z0-9]{2}$", message = "debe tener 2 caracteres") String codigoIata,
            @Positive Integer horasCheckin,
            Boolean activa) {
    }

    public record AerolineaResponse(Long id, String nombre, String codigoIata, int horasCheckin, boolean activa) {

        public static AerolineaResponse de(Aerolinea a) {
            return new AerolineaResponse(a.getId(), a.getNombre(), a.getCodigoIata(), a.getHorasCheckin(), a.isActiva());
        }
    }

    public record AeropuertoRequest(
            @NotBlank @Pattern(regexp = "^[A-Za-z]{3}$", message = "debe tener 3 letras") String codigoIata,
            @NotBlank @Size(max = 100) String nombre,
            @NotBlank @Size(max = 80) String ciudad,
            @NotBlank @Size(max = 60) String pais,
            @NotBlank @Size(max = 40) String zonaHoraria) {
    }

    public record AeropuertoResponse(String codigoIata, String nombre, String ciudad, String pais, String zonaHoraria) {

        public static AeropuertoResponse de(Aeropuerto a) {
            return new AeropuertoResponse(a.getCodigoIata(), a.getNombre(), a.getCiudad(), a.getPais(), a.getZonaHoraria());
        }
    }

    public record ProveedorRequest(
            @NotBlank @Size(max = 100) String nombre,
            @NotNull TipoProveedor tipo,
            @Size(max = 20) String telefono,
            @Email @Size(max = 120) String email,
            Boolean activo) {
    }

    public record ProveedorResponse(Long id, String nombre, TipoProveedor tipo, String telefono, String email, boolean activo) {

        public static ProveedorResponse de(Proveedor p) {
            return new ProveedorResponse(p.getId(), p.getNombre(), p.getTipo(), p.getTelefono(), p.getEmail(), p.isActivo());
        }
    }

    public record ReglaRequest(
            @NotNull Integer desplazamiento,
            @NotNull UnidadTiempo unidad,
            @Size(max = 255) String descripcion,
            @NotNull Boolean activa) {
    }

    public record ReglaResponse(Long id, TipoTarea tipoTarea, int desplazamiento, UnidadTiempo unidad,
            String descripcion, boolean activa) {

        public static ReglaResponse de(ReglaTarea r) {
            return new ReglaResponse(r.getId(), r.getTipoTarea(), r.getDesplazamiento(), r.getUnidad(),
                    r.getDescripcion(), r.isActiva());
        }
    }
}
