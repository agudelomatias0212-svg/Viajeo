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

import com.viajeo.models.Abono;
import com.viajeo.models.Servicio;
import com.viajeo.models.Viaje;
import com.viajeo.service.AbonoService;
import com.viajeo.service.ServicioService;
import com.viajeo.service.TareaService;
import com.viajeo.service.ViajeService;

// Funcionalidad 1: gestión de viajes.
@RestController
@RequestMapping("/api/viajes")
public class ViajeController {

    private final ViajeService viajeService;
    private final ServicioService servicioService;
    private final AbonoService abonoService;
    private final TareaService tareaService;

    @Autowired
    public ViajeController(ViajeService viajeService, ServicioService servicioService,
            AbonoService abonoService, TareaService tareaService) {
        this.viajeService = viajeService;
        this.servicioService = servicioService;
        this.abonoService = abonoService;
        this.tareaService = tareaService;
    }

    // Create: el viaje nace COTIZADO
    @PostMapping
    public ResponseEntity<?> create(@RequestBody Viaje viaje) {
        try {
            return ResponseEntity.ok(viajeService.create(viaje));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Read (All)
    @GetMapping
    public ResponseEntity<?> getAll() {
        return ResponseEntity.ok(viajeService.getAll());
    }

    // Read (By ID)
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        Optional<Viaje> optionalViaje = viajeService.getById(id);
        if (optionalViaje.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(optionalViaje.get());
    }

    // Update
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Integer id, @RequestBody Viaje viaje) {
        try {
            Optional<Viaje> optionalViaje = viajeService.update(id, viaje);
            if (optionalViaje.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(optionalViaje.get());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Resumen calculado: total, abonado, saldo, ganancia, fechas y estado
    @GetMapping("/{id}/resumen")
    public ResponseEntity<?> resumen(@PathVariable Integer id) {
        try {
            return ResponseEntity.ok(viajeService.resumen(id));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }

    // Confirmar: responde las tareas automáticas que se crearon
    @PostMapping("/{id}/confirmar")
    public ResponseEntity<?> confirmar(@PathVariable Integer id) {
        try {
            return ResponseEntity.ok(viajeService.confirmar(id));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Cancelar
    @PostMapping("/{id}/cancelar")
    public ResponseEntity<?> cancelar(@PathVariable Integer id) {
        try {
            return ResponseEntity.ok(viajeService.cancelar(id));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // --- Pasajeros del viaje ---

    @GetMapping("/{id}/pasajeros")
    public ResponseEntity<?> getPasajeros(@PathVariable Integer id) {
        return ResponseEntity.ok(viajeService.getPasajeros(id));
    }

    @PostMapping("/{id}/pasajeros/{idPasajero}")
    public ResponseEntity<?> addPasajero(@PathVariable Integer id, @PathVariable Integer idPasajero) {
        try {
            return ResponseEntity.ok(viajeService.addPasajero(id, idPasajero));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    @DeleteMapping("/{id}/pasajeros/{idPasajero}")
    public ResponseEntity<?> removePasajero(@PathVariable Integer id, @PathVariable Integer idPasajero) {
        try {
            return ResponseEntity.ok(viajeService.removePasajero(id, idPasajero));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // --- Servicios del viaje ---

    @GetMapping("/{id}/servicios")
    public ResponseEntity<?> getServicios(@PathVariable Integer id) {
        return ResponseEntity.ok(servicioService.getByViaje(id));
    }

    @PostMapping("/{id}/servicios")
    public ResponseEntity<?> createServicio(@PathVariable Integer id, @RequestBody Servicio servicio) {
        try {
            return ResponseEntity.ok(servicioService.create(id, servicio));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // --- Abonos del viaje ---

    @GetMapping("/{id}/abonos")
    public ResponseEntity<?> getAbonos(@PathVariable Integer id) {
        return ResponseEntity.ok(abonoService.getByViaje(id));
    }

    @PostMapping("/{id}/abonos")
    public ResponseEntity<?> createAbono(@PathVariable Integer id, @RequestBody Abono abono) {
        try {
            return ResponseEntity.ok(abonoService.create(id, abono));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    @DeleteMapping("/abonos/{idAbono}")
    public ResponseEntity<?> deleteAbono(@PathVariable Integer idAbono) {
        boolean deleted = abonoService.delete(idAbono);
        return deleted ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }

    // --- Tareas del viaje ---

    @GetMapping("/{id}/tareas")
    public ResponseEntity<?> getTareas(@PathVariable Integer id) {
        return ResponseEntity.ok(tareaService.getByViaje(id));
    }
}
