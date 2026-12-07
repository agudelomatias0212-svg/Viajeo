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

import com.viajeo.models.AutorizacionDatos;
import com.viajeo.service.AutorizacionDatosService;

// Autorizaciones de tratamiento de datos de los clientes.
@RestController
@RequestMapping("/api/autorizaciones")
public class AutorizacionDatosController {

    private final AutorizacionDatosService autorizacionDatosService;

    @Autowired
    public AutorizacionDatosController(AutorizacionDatosService autorizacionDatosService) {
        this.autorizacionDatosService = autorizacionDatosService;
    }

    // Create
    @PostMapping
    public ResponseEntity<?> create(@RequestBody AutorizacionDatos autorizacionDatos) {
        try {
            return ResponseEntity.ok(autorizacionDatosService.create(autorizacionDatos));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Read (All)
    @GetMapping
    public ResponseEntity<?> getAll() {
        return ResponseEntity.ok(autorizacionDatosService.getAll());
    }

    // Read (por cliente)
    @GetMapping("/cliente/{idCliente}")
    public ResponseEntity<?> getByCliente(@PathVariable Integer idCliente) {
        return ResponseEntity.ok(autorizacionDatosService.getByCliente(idCliente));
    }

    // Read (By ID)
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        Optional<AutorizacionDatos> optionalAutorizacionDatos = autorizacionDatosService.getById(id);
        if (optionalAutorizacionDatos.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(optionalAutorizacionDatos.get());
    }
}
