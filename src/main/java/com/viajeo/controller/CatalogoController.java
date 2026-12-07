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
import com.viajeo.models.Aeropuerto;
import com.viajeo.models.Proveedor;
import com.viajeo.models.ReglaTarea;
import com.viajeo.service.CatalogoService;

// Listas de apoyo: aerolíneas, aeropuertos, proveedores y reglas de tareas.
@RestController
@RequestMapping("/api")
public class CatalogoController {

    private final CatalogoService catalogoService;

    @Autowired
    public CatalogoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    // --- Aerolíneas ---

    @GetMapping("/aerolineas")
    public ResponseEntity<?> getAerolineas() {
        return ResponseEntity.ok(catalogoService.getAerolineas());
    }

    @PostMapping("/aerolineas")
    public ResponseEntity<?> createAerolinea(@RequestBody Aerolinea aerolinea) {
        try {
            return ResponseEntity.ok(catalogoService.createAerolinea(aerolinea));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    @PutMapping("/aerolineas/{id}")
    public ResponseEntity<?> updateAerolinea(@PathVariable Integer id, @RequestBody Aerolinea aerolinea) {
        try {
            Optional<Aerolinea> optionalAerolinea = catalogoService.updateAerolinea(id, aerolinea);
            if (optionalAerolinea.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(optionalAerolinea.get());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // --- Aeropuertos ---

    @GetMapping("/aeropuertos")
    public ResponseEntity<?> getAeropuertos() {
        return ResponseEntity.ok(catalogoService.getAeropuertos());
    }

    @PostMapping("/aeropuertos")
    public ResponseEntity<?> createAeropuerto(@RequestBody Aeropuerto aeropuerto) {
        try {
            return ResponseEntity.ok(catalogoService.createAeropuerto(aeropuerto));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    @PutMapping("/aeropuertos/{codigoIata}")
    public ResponseEntity<?> updateAeropuerto(@PathVariable String codigoIata, @RequestBody Aeropuerto aeropuerto) {
        try {
            Optional<Aeropuerto> optionalAeropuerto = catalogoService.updateAeropuerto(codigoIata, aeropuerto);
            if (optionalAeropuerto.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(optionalAeropuerto.get());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // --- Proveedores ---

    @GetMapping("/proveedores")
    public ResponseEntity<?> getProveedores() {
        return ResponseEntity.ok(catalogoService.getProveedores());
    }

    @PostMapping("/proveedores")
    public ResponseEntity<?> createProveedor(@RequestBody Proveedor proveedor) {
        try {
            return ResponseEntity.ok(catalogoService.createProveedor(proveedor));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    @PutMapping("/proveedores/{id}")
    public ResponseEntity<?> updateProveedor(@PathVariable Integer id, @RequestBody Proveedor proveedor) {
        try {
            Optional<Proveedor> optionalProveedor = catalogoService.updateProveedor(id, proveedor);
            if (optionalProveedor.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(optionalProveedor.get());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // --- Reglas de tareas ---

    @GetMapping("/reglas-tarea")
    public ResponseEntity<?> getReglas() {
        return ResponseEntity.ok(catalogoService.getReglas());
    }

    @PutMapping("/reglas-tarea/{id}")
    public ResponseEntity<?> updateRegla(@PathVariable Integer id, @RequestBody ReglaTarea regla) {
        try {
            Optional<ReglaTarea> optionalRegla = catalogoService.updateRegla(id, regla);
            if (optionalRegla.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(optionalRegla.get());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
}
