package com.viajeo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.viajeo.SoloAdmin;
import com.viajeo.controller.CatalogoDto.AerolineaRequest;
import com.viajeo.controller.CatalogoDto.AerolineaResponse;
import com.viajeo.controller.CatalogoDto.AeropuertoRequest;
import com.viajeo.controller.CatalogoDto.AeropuertoResponse;
import com.viajeo.controller.CatalogoDto.ProveedorRequest;
import com.viajeo.controller.CatalogoDto.ProveedorResponse;
import com.viajeo.controller.CatalogoDto.ReglaRequest;
import com.viajeo.controller.CatalogoDto.ReglaResponse;
import com.viajeo.service.CatalogoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
@Tag(name = "3. Catálogos", description = "Aerolíneas, aeropuertos, proveedores y reglas de tareas")
public class CatalogoController {

    private final CatalogoService catalogoService;

    public CatalogoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    @GetMapping("/aerolineas")
    @Operation(summary = "Listar aerolíneas")
    public List<AerolineaResponse> aerolineas() {
        return catalogoService.listarAerolineas();
    }

    @PostMapping("/aerolineas")
    @SoloAdmin
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear aerolínea (ADMIN)",
            description = "horasCheckin = horas antes del vuelo en que se habilita el check-in (RF35).")
    public AerolineaResponse crearAerolinea(@Valid @RequestBody AerolineaRequest req) {
        return catalogoService.crearAerolinea(req);
    }

    @PutMapping("/aerolineas/{id}")
    @SoloAdmin
    @Operation(summary = "Editar o desactivar aerolínea (ADMIN)")
    public AerolineaResponse actualizarAerolinea(@PathVariable Long id, @Valid @RequestBody AerolineaRequest req) {
        return catalogoService.actualizarAerolinea(id, req);
    }

    @GetMapping("/aeropuertos")
    @Operation(summary = "Listar aeropuertos")
    public List<AeropuertoResponse> aeropuertos() {
        return catalogoService.listarAeropuertos();
    }

    @PostMapping("/aeropuertos")
    @SoloAdmin
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear aeropuerto (ADMIN)", description = "La zona horaria debe ser válida, ej. America/Bogota.")
    public AeropuertoResponse crearAeropuerto(@Valid @RequestBody AeropuertoRequest req) {
        return catalogoService.crearAeropuerto(req);
    }

    @PutMapping("/aeropuertos/{codigo}")
    @SoloAdmin
    @Operation(summary = "Editar aeropuerto (ADMIN)")
    public AeropuertoResponse actualizarAeropuerto(@PathVariable String codigo, @Valid @RequestBody AeropuertoRequest req) {
        return catalogoService.actualizarAeropuerto(codigo, req);
    }

    @GetMapping("/proveedores")
    @Operation(summary = "Listar proveedores")
    public List<ProveedorResponse> proveedores() {
        return catalogoService.listarProveedores();
    }

    @PostMapping("/proveedores")
    @SoloAdmin
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear proveedor (ADMIN)")
    public ProveedorResponse crearProveedor(@Valid @RequestBody ProveedorRequest req) {
        return catalogoService.crearProveedor(req);
    }

    @PutMapping("/proveedores/{id}")
    @SoloAdmin
    @Operation(summary = "Editar o desactivar proveedor (ADMIN)")
    public ProveedorResponse actualizarProveedor(@PathVariable Long id, @Valid @RequestBody ProveedorRequest req) {
        return catalogoService.actualizarProveedor(id, req);
    }

    @GetMapping("/reglas-tarea")
    @Operation(summary = "Listar reglas de tareas automáticas")
    public List<ReglaResponse> reglas() {
        return catalogoService.listarReglas();
    }

    @PutMapping("/reglas-tarea/{id}")
    @SoloAdmin
    @Operation(summary = "Editar una regla de tarea (ADMIN)",
            description = "Desplazamiento negativo = antes del evento; positivo = después.")
    public ReglaResponse actualizarRegla(@PathVariable Long id, @Valid @RequestBody ReglaRequest req) {
        return catalogoService.actualizarRegla(id, req);
    }
}
