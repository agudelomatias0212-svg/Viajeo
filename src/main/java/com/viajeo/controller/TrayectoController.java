package com.viajeo.controller;

import java.util.Optional;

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

import com.viajeo.models.Trayecto;
import com.viajeo.service.TrayectoService;

// Trayectos de un vuelo: ida, regreso o tramo.
@RestController
@RequestMapping("/api/trayectos")
public class TrayectoController {

    private final TrayectoService trayectoService;

    @Autowired
    public TrayectoController(TrayectoService trayectoService) {
        this.trayectoService = trayectoService;
    }

    // Create
    @PostMapping
    public ResponseEntity<?> create(@RequestBody Trayecto trayecto) {
        try {
            return ResponseEntity.ok(trayectoService.create(trayecto));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Read (All)
    @GetMapping
    public ResponseEntity<?> getAll() {
        return ResponseEntity.ok(trayectoService.getAll());
    }

    // Read (por servicio)
    @GetMapping("/servicio/{idServicio}")
    public ResponseEntity<?> getByServicio(@PathVariable Integer idServicio) {
        return ResponseEntity.ok(trayectoService.getByServicio(idServicio));
    }

    // Read (By ID)
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        Optional<Trayecto> optionalTrayecto = trayectoService.getById(id);
        if (optionalTrayecto.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(optionalTrayecto.get());
    }

    // Delete
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Integer id) {
        try {
            boolean deleted = trayectoService.delete(id);
            return deleted ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
}
