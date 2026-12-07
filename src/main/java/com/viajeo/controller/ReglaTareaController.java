package com.viajeo.controller;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.viajeo.models.ReglaTarea;
import com.viajeo.service.ReglaTareaService;

// Reglas de las tareas automáticas.
@RestController
@RequestMapping("/api/reglas-tarea")
public class ReglaTareaController {

    private final ReglaTareaService reglaTareaService;

    @Autowired
    public ReglaTareaController(ReglaTareaService reglaTareaService) {
        this.reglaTareaService = reglaTareaService;
    }

    // Read (All)
    @GetMapping
    public ResponseEntity<?> getAll() {
        return ResponseEntity.ok(reglaTareaService.getAll());
    }

    // Read (By ID)
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        Optional<ReglaTarea> optionalReglaTarea = reglaTareaService.getById(id);
        if (optionalReglaTarea.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(optionalReglaTarea.get());
    }

    // Update
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Integer id, @RequestBody ReglaTarea reglaTarea) {
        try {
            Optional<ReglaTarea> optionalReglaTarea = reglaTareaService.update(id, reglaTarea);
            if (optionalReglaTarea.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(optionalReglaTarea.get());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
}
