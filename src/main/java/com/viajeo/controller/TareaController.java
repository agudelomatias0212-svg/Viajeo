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

import com.viajeo.models.Tarea;
import com.viajeo.service.TareaService;

// Funcionalidad 2: tareas automáticas (y las manuales del asesor).
@RestController
@RequestMapping("/api/tareas")
public class TareaController {

    private final TareaService tareaService;

    @Autowired
    public TareaController(TareaService tareaService) {
        this.tareaService = tareaService;
    }

    // Read (All)
    @GetMapping
    public ResponseEntity<?> getAll() {
        return ResponseEntity.ok(tareaService.getAll());
    }

    // Tablero del día: tareas vencidas, de hoy, de los próximos 7 días y saldos por cobrar
    @GetMapping("/tablero")
    public ResponseEntity<?> tablero() {
        return ResponseEntity.ok(tareaService.tablero());
    }

    // Por estado: PENDIENTE, COMPLETADA o CANCELADA
    @GetMapping("/estado/{estado}")
    public ResponseEntity<?> getByEstado(@PathVariable String estado) {
        try {
            return ResponseEntity.ok(tareaService.getByEstado(estado));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Read (por viaje)
    @GetMapping("/viaje/{idViaje}")
    public ResponseEntity<?> getByViaje(@PathVariable Integer idViaje) {
        return ResponseEntity.ok(tareaService.getByViaje(idViaje));
    }

    // Read (By ID)
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        Optional<Tarea> optionalTarea = tareaService.getById(id);
        if (optionalTarea.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(optionalTarea.get());
    }

    // Create: tarea manual
    @PostMapping
    public ResponseEntity<?> create(@RequestBody Tarea tarea) {
        try {
            return ResponseEntity.ok(tareaService.create(tarea));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Update: solo tareas manuales pendientes
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Integer id, @RequestBody Tarea tarea) {
        try {
            Optional<Tarea> optionalTarea = tareaService.update(id, tarea);
            if (optionalTarea.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(optionalTarea.get());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Completar: en el cuerpo van completadaPor (id del usuario) y, si es entrega de paquete, medioEntrega
    @PostMapping("/{id}/completar")
    public ResponseEntity<?> completar(@PathVariable Integer id, @RequestBody Tarea datos) {
        try {
            return ResponseEntity.ok(tareaService.completar(id, datos));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Cancelar: solo tareas manuales pendientes
    @PostMapping("/{id}/cancelar")
    public ResponseEntity<?> cancelar(@PathVariable Integer id) {
        try {
            return ResponseEntity.ok(tareaService.cancelar(id));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
}
