package com.viajeo.controller;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.viajeo.models.SegmentoVuelo;
import com.viajeo.service.SegmentoVueloService;

// Segmentos de un trayecto: un segmento por cada avión.
@RestController
@RequestMapping("/api/segmentos")
public class SegmentoVueloController {

    private final SegmentoVueloService segmentoVueloService;

    @Autowired
    public SegmentoVueloController(SegmentoVueloService segmentoVueloService) {
        this.segmentoVueloService = segmentoVueloService;
    }

    // Create
    @PostMapping
    public ResponseEntity<?> create(@RequestBody SegmentoVuelo segmentoVuelo) {
        try {
            return ResponseEntity.ok(segmentoVueloService.create(segmentoVuelo));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Read (All)
    @GetMapping
    public ResponseEntity<?> getAll() {
        return ResponseEntity.ok(segmentoVueloService.getAll());
    }

    // Read (por trayecto)
    @GetMapping("/trayecto/{idTrayecto}")
    public ResponseEntity<?> getByTrayecto(@PathVariable Integer idTrayecto) {
        return ResponseEntity.ok(segmentoVueloService.getByTrayecto(idTrayecto));
    }

    // Read (By ID)
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        Optional<SegmentoVuelo> optionalSegmentoVuelo = segmentoVueloService.getById(id);
        if (optionalSegmentoVuelo.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(optionalSegmentoVuelo.get());
    }

    // Update
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Integer id, @RequestBody SegmentoVuelo segmentoVuelo) {
        try {
            Optional<SegmentoVuelo> optionalSegmentoVuelo = segmentoVueloService.update(id, segmentoVuelo);
            if (optionalSegmentoVuelo.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(optionalSegmentoVuelo.get());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Delete
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Integer id) {
        try {
            boolean deleted = segmentoVueloService.delete(id);
            return deleted ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
}
