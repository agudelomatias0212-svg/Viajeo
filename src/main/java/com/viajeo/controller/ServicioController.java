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
import com.viajeo.models.Servicio;
import com.viajeo.models.Trayecto;
import com.viajeo.service.ServicioService;

// Servicios de un viaje y, para los vuelos, sus trayectos y segmentos.
// (Para crear un servicio se usa POST /api/viajes/{id}/servicios.)
@RestController
@RequestMapping("/api")
public class ServicioController {

    private final ServicioService servicioService;

    @Autowired
    public ServicioController(ServicioService servicioService) {
        this.servicioService = servicioService;
    }

    // --- Servicios ---

    @GetMapping("/servicios/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        Optional<Servicio> optionalServicio = servicioService.getById(id);
        if (optionalServicio.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(optionalServicio.get());
    }

    @PutMapping("/servicios/{id}")
    public ResponseEntity<?> update(@PathVariable Integer id, @RequestBody Servicio servicio) {
        try {
            Optional<Servicio> optionalServicio = servicioService.update(id, servicio);
            if (optionalServicio.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(optionalServicio.get());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    @DeleteMapping("/servicios/{id}")
    public ResponseEntity<?> delete(@PathVariable Integer id) {
        try {
            boolean deleted = servicioService.delete(id);
            return deleted ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // --- Trayectos de un vuelo ---

    @GetMapping("/servicios/{id}/trayectos")
    public ResponseEntity<?> getTrayectos(@PathVariable Integer id) {
        return ResponseEntity.ok(servicioService.getTrayectos(id));
    }

    @PostMapping("/servicios/{id}/trayectos")
    public ResponseEntity<?> createTrayecto(@PathVariable Integer id, @RequestBody Trayecto trayecto) {
        try {
            return ResponseEntity.ok(servicioService.createTrayecto(id, trayecto));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    @DeleteMapping("/trayectos/{id}")
    public ResponseEntity<?> deleteTrayecto(@PathVariable Integer id) {
        try {
            boolean deleted = servicioService.deleteTrayecto(id);
            return deleted ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // --- Segmentos de un trayecto ---

    @GetMapping("/trayectos/{id}/segmentos")
    public ResponseEntity<?> getSegmentos(@PathVariable Integer id) {
        return ResponseEntity.ok(servicioService.getSegmentos(id));
    }

    @PostMapping("/trayectos/{id}/segmentos")
    public ResponseEntity<?> createSegmento(@PathVariable Integer id, @RequestBody SegmentoVuelo segmento) {
        try {
            return ResponseEntity.ok(servicioService.createSegmento(id, segmento));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    @PutMapping("/segmentos/{id}")
    public ResponseEntity<?> updateSegmento(@PathVariable Integer id, @RequestBody SegmentoVuelo segmento) {
        try {
            Optional<SegmentoVuelo> optionalSegmento = servicioService.updateSegmento(id, segmento);
            if (optionalSegmento.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(optionalSegmento.get());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    @DeleteMapping("/segmentos/{id}")
    public ResponseEntity<?> deleteSegmento(@PathVariable Integer id) {
        try {
            boolean deleted = servicioService.deleteSegmento(id);
            return deleted ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
}
