package com.viajeo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.viajeo.controller.PasajeroDto.PasajeroRequest;
import com.viajeo.controller.PasajeroDto.PasajeroResponse;
import com.viajeo.service.PasajeroService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/pasajeros")
@Tag(name = "5. Pasajeros", description = "Quien viaja (puede ser o no el cliente)")
public class PasajeroController {

    private final PasajeroService pasajeroService;

    public PasajeroController(PasajeroService pasajeroService) {
        this.pasajeroService = pasajeroService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar pasajero",
            description = "Tipo + número de documento debe ser único. clienteId solo si el pasajero es el mismo cliente.")
    public PasajeroResponse crear(@Valid @RequestBody PasajeroRequest req) {
        return pasajeroService.crear(req);
    }

    @GetMapping
    @Operation(summary = "Buscar pasajeros por número de documento", description = "Sin documento lista todos.")
    public List<PasajeroResponse> listar(@RequestParam(required = false) String documento) {
        return pasajeroService.listar(documento);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver un pasajero")
    public PasajeroResponse obtener(@PathVariable Long id) {
        return pasajeroService.obtener(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar un pasajero")
    public PasajeroResponse actualizar(@PathVariable Long id, @Valid @RequestBody PasajeroRequest req) {
        return pasajeroService.actualizar(id, req);
    }
}
