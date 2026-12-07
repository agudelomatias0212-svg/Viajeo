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

import com.viajeo.models.Abono;
import com.viajeo.service.AbonoService;

// Abonos (pagos del cliente) de un viaje.
@RestController
@RequestMapping("/api/abonos")
public class AbonoController {

    private final AbonoService abonoService;

    @Autowired
    public AbonoController(AbonoService abonoService) {
        this.abonoService = abonoService;
    }

    // Create
    @PostMapping
    public ResponseEntity<?> create(@RequestBody Abono abono) {
        try {
            return ResponseEntity.ok(abonoService.create(abono));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Read (All)
    @GetMapping
    public ResponseEntity<?> getAll() {
        return ResponseEntity.ok(abonoService.getAll());
    }

    // Read (por viaje)
    @GetMapping("/viaje/{idViaje}")
    public ResponseEntity<?> getByViaje(@PathVariable Integer idViaje) {
        return ResponseEntity.ok(abonoService.getByViaje(idViaje));
    }

    // Read (By ID)
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        Optional<Abono> optionalAbono = abonoService.getById(id);
        if (optionalAbono.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(optionalAbono.get());
    }

    // Delete
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Integer id) {
        try {
            boolean deleted = abonoService.delete(id);
            return deleted ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
}
