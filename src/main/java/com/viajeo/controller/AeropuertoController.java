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

import com.viajeo.models.Aeropuerto;
import com.viajeo.service.AeropuertoService;

// Aeropuertos (el id es el código IATA).
@RestController
@RequestMapping("/api/aeropuertos")
public class AeropuertoController {

    private final AeropuertoService aeropuertoService;

    @Autowired
    public AeropuertoController(AeropuertoService aeropuertoService) {
        this.aeropuertoService = aeropuertoService;
    }

    // Create
    @PostMapping
    public ResponseEntity<?> create(@RequestBody Aeropuerto aeropuerto) {
        try {
            return ResponseEntity.ok(aeropuertoService.create(aeropuerto));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Read (All)
    @GetMapping
    public ResponseEntity<?> getAll() {
        return ResponseEntity.ok(aeropuertoService.getAll());
    }

    // Read (By ID)
    @GetMapping("/{codigoIata}")
    public ResponseEntity<?> getById(@PathVariable String codigoIata) {
        Optional<Aeropuerto> optionalAeropuerto = aeropuertoService.getById(codigoIata);
        if (optionalAeropuerto.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(optionalAeropuerto.get());
    }

    // Update
    @PutMapping("/{codigoIata}")
    public ResponseEntity<?> update(@PathVariable String codigoIata, @RequestBody Aeropuerto aeropuerto) {
        try {
            Optional<Aeropuerto> optionalAeropuerto = aeropuertoService.update(codigoIata, aeropuerto);
            if (optionalAeropuerto.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(optionalAeropuerto.get());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
}
