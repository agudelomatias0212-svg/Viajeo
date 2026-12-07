package com.viajeo.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.Pasajero;
import com.viajeo.repository.ClienteRepository;
import com.viajeo.repository.PasajeroRepository;
import com.viajeo.repository.ViajePasajeroRepository;

@Service
public class PasajeroService {
    private static final List<String> TIPOS_DOCUMENTO = List.of("CC", "TI", "CE", "PASAPORTE", "RC");

    private final PasajeroRepository pasajeroRepository;
    private final ClienteRepository clienteRepository;
    private final ViajePasajeroRepository viajePasajeroRepository;

    @Autowired
    public PasajeroService(PasajeroRepository pasajeroRepository, ClienteRepository clienteRepository,
            ViajePasajeroRepository viajePasajeroRepository) {
        this.pasajeroRepository = pasajeroRepository;
        this.clienteRepository = clienteRepository;
        this.viajePasajeroRepository = viajePasajeroRepository;
    }

    public Pasajero create(Pasajero pasajero) {
        validar(pasajero, null);
        pasajero.setId(null);
        return pasajeroRepository.create(pasajero);
    }

    public List<Pasajero> getAll() {
        return pasajeroRepository.findAll();
    }

    public Optional<Pasajero> getById(Integer id) {
        return pasajeroRepository.findById(id);
    }

    public Optional<Pasajero> update(Integer id, Pasajero pasajero) {
        if (pasajeroRepository.findById(id).isEmpty()) {
            return Optional.empty();
        }
        validar(pasajero, id);
        pasajero.setId(id);
        return Optional.of(pasajeroRepository.update(pasajero));
    }

    public boolean delete(Integer id) {
        if (!viajePasajeroRepository.findByIdPasajero(id).isEmpty()) {
            throw new IllegalArgumentException("El pasajero está en un viaje y no se puede eliminar");
        }
        return pasajeroRepository.delete(id);
    }

    // idPropio es null al crear; al actualizar es el id del mismo pasajero para no compararlo consigo mismo.
    private void validar(Pasajero pasajero, Integer idPropio) {
        Utilidades.requerido(pasajero.getNombres(), "nombres");
        Utilidades.requerido(pasajero.getApellidos(), "apellidos");
        Utilidades.opcion(pasajero.getTipoDocumento(), "tipoDocumento", TIPOS_DOCUMENTO);
        Utilidades.requerido(pasajero.getNumeroDocumento(), "numeroDocumento");
        Utilidades.requerido(pasajero.getFechaNacimiento(), "fechaNacimiento");
        if (pasajero.getFechaNacimiento().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de nacimiento no puede ser futura");
        }
        if (pasajero.getIdCliente() != null && clienteRepository.findById(pasajero.getIdCliente()).isEmpty()) {
            throw new IllegalArgumentException("No existe el cliente " + pasajero.getIdCliente());
        }
        for (Pasajero otro : pasajeroRepository.findByNumeroDocumento(pasajero.getNumeroDocumento())) {
            boolean mismoTipo = otro.getTipoDocumento().equals(pasajero.getTipoDocumento());
            if (mismoTipo && !otro.getId().equals(idPropio)) {
                throw new IllegalArgumentException("Ya existe un pasajero con ese documento");
            }
        }
    }
}
