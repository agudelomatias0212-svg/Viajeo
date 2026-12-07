package com.viajeo.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.viajeo.models.ViajePasajero;
import com.viajeo.service.ViajePasajeroService;

// Pasajeros que van en cada viaje.
@RestController
@RequestMapping("/api/viaje-pasajeros")
public class ViajePasajeroController {

    private final ViajePasajeroService viajePasajeroService;

    @Autowired
    public ViajePasajeroController(ViajePasajeroService viajePasajeroService) {
        this.viajePasajeroService = viajePasajeroService;
    }

    // Create
    @PostMapping
    public ResponseEntity<?> create(@RequestBody ViajePasajero viajePasajero) {
        try {
            return ResponseEntity.ok(viajePasajeroService.create(viajePasajero));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Read (All)
    @GetMapping
    public ResponseEntity<?> getAll() {
        return ResponseEntity.ok(viajePasajeroService.getAll());
    }

    // Read (por viaje)
    @GetMapping("/viaje/{idViaje}")
    public ResponseEntity<?> getByViaje(@PathVariable Integer idViaje) {
        return ResponseEntity.ok(viajePasajeroService.getByViaje(idViaje));
    }

    // Datos completos de los pasajeros de un viaje
    @GetMapping("/viaje/{idViaje}/pasajeros")
    public ResponseEntity<?> getPasajeros(@PathVariable Integer idViaje) {
        return ResponseEntity.ok(viajePasajeroService.getPasajeros(idViaje));
    }

    // Delete
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Integer id) {
        try {
            boolean deleted = viajePasajeroService.delete(id);
            return deleted ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
}
