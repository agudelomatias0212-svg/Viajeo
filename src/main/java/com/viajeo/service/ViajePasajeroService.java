package com.viajeo.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.Pasajero;
import com.viajeo.models.Viaje;
import com.viajeo.models.ViajePasajero;
import com.viajeo.repository.PasajeroRepository;
import com.viajeo.repository.ViajePasajeroRepository;

// Tabla intermedia entre viajes y pasajeros: dice qué pasajeros van en cada viaje.
@Service
public class ViajePasajeroService {
    private final ViajePasajeroRepository viajePasajeroRepository;
    private final PasajeroRepository pasajeroRepository;
    private final ReglasViajeService reglasViajeService;

    @Autowired
    public ViajePasajeroService(ViajePasajeroRepository viajePasajeroRepository, PasajeroRepository pasajeroRepository,
            ReglasViajeService reglasViajeService) {
        this.viajePasajeroRepository = viajePasajeroRepository;
        this.pasajeroRepository = pasajeroRepository;
        this.reglasViajeService = reglasViajeService;
    }

    // Agrega un pasajero a un viaje: llega con idViaje e idPasajero.
    public ViajePasajero create(ViajePasajero viajePasajero) {
        reglasViajeService.viajeEditable(viajePasajero.getIdViaje());
        Utilidades.requerido(viajePasajero.getIdPasajero(), "idPasajero");
        if (pasajeroRepository.findById(viajePasajero.getIdPasajero()).isEmpty()) {
            throw new IllegalArgumentException("No existe el pasajero " + viajePasajero.getIdPasajero());
        }
        for (ViajePasajero otro : viajePasajeroRepository.findByIdViaje(viajePasajero.getIdViaje())) {
            if (otro.getIdPasajero().equals(viajePasajero.getIdPasajero())) {
                throw new IllegalArgumentException("El pasajero ya está en el viaje");
            }
        }
        viajePasajero.setId(null);
        return viajePasajeroRepository.create(viajePasajero);
    }

    public List<ViajePasajero> getAll() {
        return viajePasajeroRepository.findAll();
    }

    public List<ViajePasajero> getByViaje(Integer idViaje) {
        return viajePasajeroRepository.findByIdViaje(idViaje);
    }

    // Los datos completos de los pasajeros de un viaje.
    public List<Pasajero> getPasajeros(Integer idViaje) {
        List<Pasajero> pasajeros = new ArrayList<>();
        for (ViajePasajero viajePasajero : viajePasajeroRepository.findByIdViaje(idViaje)) {
            Optional<Pasajero> pasajero = pasajeroRepository.findById(viajePasajero.getIdPasajero());
            if (pasajero.isPresent()) {
                pasajeros.add(pasajero.get());
            }
        }
        return pasajeros;
    }

    // Saca un pasajero del viaje. Un viaje confirmado no puede quedar sin pasajeros.
    public boolean delete(Integer id) {
        Optional<ViajePasajero> optionalViajePasajero = viajePasajeroRepository.findById(id);
        if (optionalViajePasajero.isEmpty()) {
            return false;
        }
        Integer idViaje = optionalViajePasajero.get().getIdViaje();
        Viaje viaje = reglasViajeService.viajeEditable(idViaje);
        if (viaje.getEstado().equals("CONFIRMADO") && viajePasajeroRepository.findByIdViaje(idViaje).size() == 1) {
            throw new IllegalArgumentException("Un viaje confirmado no puede quedar sin pasajeros");
        }
        return viajePasajeroRepository.delete(id);
    }
}
