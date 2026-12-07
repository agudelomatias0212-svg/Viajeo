package com.viajeo.controller;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.viajeo.models.Aerolinea;
import com.viajeo.service.AerolineaService;

// Aerolíneas y sus horas de check-in.
@RestController
@RequestMapping("/api/aerolineas")
public class AerolineaController {

    private final AerolineaService aerolineaService;

    @Autowired
    public AerolineaController(AerolineaService aerolineaService) {
        this.aerolineaService = aerolineaService;
    }

    // Create
    @PostMapping
    public ResponseEntity<?> create(@RequestBody Aerolinea aerolinea) {
        try {
            return ResponseEntity.ok(aerolineaService.create(aerolinea));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Read (All)
    @GetMapping
    public ResponseEntity<?> getAll() {
        return ResponseEntity.ok(aerolineaService.getAll());
    }

    // Read (By ID)
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        Optional<Aerolinea> optionalAerolinea = aerolineaService.getById(id);
        if (optionalAerolinea.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(optionalAerolinea.get());
    }

    // Update
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Integer id, @RequestBody Aerolinea aerolinea) {
        try {
            Optional<Aerolinea> optionalAerolinea = aerolineaService.update(id, aerolinea);
            if (optionalAerolinea.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(optionalAerolinea.get());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
}
