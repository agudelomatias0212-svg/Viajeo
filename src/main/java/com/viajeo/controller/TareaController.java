package com.viajeo.controller;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.viajeo.models.Tarea;
import com.viajeo.service.TareaService;

// Funcionalidad 2: tareas automáticas. No hay "crear tarea": se crean solas al confirmar un viaje.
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

    // Read (por viaje)
    @GetMapping("/viaje/{idViaje}")
    public ResponseEntity<?> getByViaje(@PathVariable Integer idViaje) {
        return ResponseEntity.ok(tareaService.getByViaje(idViaje));
    }

    // Read (por estado): PENDIENTE, COMPLETADA o CANCELADA
    @GetMapping("/estado/{estado}")
    public ResponseEntity<?> getByEstado(@PathVariable String estado) {
        try {
            return ResponseEntity.ok(tareaService.getByEstado(estado));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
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

    // Completar: en el cuerpo va completadaPor (el id del usuario que la hizo)
    @PostMapping("/{id}/completar")
    public ResponseEntity<?> completar(@PathVariable Integer id, @RequestBody Tarea datos) {
        try {
            Optional<Tarea> optionalTarea = tareaService.completar(id, datos);
            if (optionalTarea.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(optionalTarea.get());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
}
