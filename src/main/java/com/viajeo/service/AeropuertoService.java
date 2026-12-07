package com.viajeo.service;

import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.Aeropuerto;
import com.viajeo.repository.AeropuertoRepository;

// Aeropuertos. Su id es el código IATA de 3 letras (BOG, CUN...) y guardan su zona horaria.
@Service
public class AeropuertoService {
    private final AeropuertoRepository aeropuertoRepository;

    @Autowired
    public AeropuertoService(AeropuertoRepository aeropuertoRepository) {
        this.aeropuertoRepository = aeropuertoRepository;
    }

    public Aeropuerto create(Aeropuerto aeropuerto) {
        validar(aeropuerto);
        if (aeropuertoRepository.findById(aeropuerto.getCodigoIata()).isPresent()) {
            throw new IllegalArgumentException("Ya existe el aeropuerto " + aeropuerto.getCodigoIata());
        }
        return aeropuertoRepository.create(aeropuerto);
    }

    public List<Aeropuerto> getAll() {
        return aeropuertoRepository.findAll();
    }

    public Optional<Aeropuerto> getById(String codigoIata) {
        return aeropuertoRepository.findById(codigoIata.toUpperCase());
    }

    public Optional<Aeropuerto> update(String codigoIata, Aeropuerto aeropuerto) {
        if (aeropuertoRepository.findById(codigoIata.toUpperCase()).isEmpty()) {
            return Optional.empty();
        }
        aeropuerto.setCodigoIata(codigoIata);
        validar(aeropuerto);
        return Optional.of(aeropuertoRepository.update(aeropuerto));
    }

    private void validar(Aeropuerto aeropuerto) {
        Utilidades.requerido(aeropuerto.getCodigoIata(), "codigoIata");
        aeropuerto.setCodigoIata(aeropuerto.getCodigoIata().trim().toUpperCase());
        if (aeropuerto.getCodigoIata().length() != 3) {
            throw new IllegalArgumentException("El código IATA del aeropuerto tiene 3 letras");
        }
        Utilidades.requerido(aeropuerto.getNombre(), "nombre");
        Utilidades.requerido(aeropuerto.getCiudad(), "ciudad");
        Utilidades.requerido(aeropuerto.getPais(), "pais");
        Utilidades.requerido(aeropuerto.getZonaHoraria(), "zonaHoraria");
        try {
            ZoneId.of(aeropuerto.getZonaHoraria());
        } catch (Exception e) {
            throw new IllegalArgumentException("La zona horaria no existe (ejemplo válido: America/Bogota)");
        }
    }
}
