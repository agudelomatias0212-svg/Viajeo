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

import com.viajeo.models.AutorizacionDatos;
import com.viajeo.models.Cliente;
import com.viajeo.service.ClienteService;

@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteService clienteService;

    @Autowired
    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    // Create
    @PostMapping
    public ResponseEntity<?> create(@RequestBody Cliente cliente) {
        try {
            return ResponseEntity.ok(clienteService.create(cliente));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Read (All)
    @GetMapping
    public ResponseEntity<?> getAll() {
        return ResponseEntity.ok(clienteService.getAll());
    }

    // Buscar por nombres, apellidos o teléfono
    @GetMapping("/buscar/{texto}")
    public ResponseEntity<?> buscar(@PathVariable String texto) {
        return ResponseEntity.ok(clienteService.buscar(texto));
    }

    // Read (By ID)
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        Optional<Cliente> optionalCliente = clienteService.getById(id);
        if (optionalCliente.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(optionalCliente.get());
    }

    // Update
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Integer id, @RequestBody Cliente cliente) {
        try {
            Optional<Cliente> optionalCliente = clienteService.update(id, cliente);
            if (optionalCliente.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(optionalCliente.get());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Delete
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Integer id) {
        try {
            boolean deleted = clienteService.delete(id);
            return deleted ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Autorizaciones de tratamiento de datos del cliente
    @GetMapping("/{id}/autorizaciones")
    public ResponseEntity<?> getAutorizaciones(@PathVariable Integer id) {
        return ResponseEntity.ok(clienteService.getAutorizaciones(id));
    }

    @PostMapping("/{id}/autorizaciones")
    public ResponseEntity<?> createAutorizacion(@PathVariable Integer id, @RequestBody AutorizacionDatos autorizacion) {
        try {
            return ResponseEntity.ok(clienteService.createAutorizacion(id, autorizacion));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
}
