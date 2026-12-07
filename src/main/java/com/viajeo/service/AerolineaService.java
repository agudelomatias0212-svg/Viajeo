package com.viajeo.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.Aerolinea;
import com.viajeo.repository.AerolineaRepository;

// Aerolíneas. Cada una abre el check-in con distintas horas de anticipación.
@Service
public class AerolineaService {
    private final AerolineaRepository aerolineaRepository;

    @Autowired
    public AerolineaService(AerolineaRepository aerolineaRepository) {
        this.aerolineaRepository = aerolineaRepository;
    }

    public Aerolinea create(Aerolinea aerolinea) {
        validar(aerolinea);
        aerolinea.setId(null);
        return aerolineaRepository.create(aerolinea);
    }

    public List<Aerolinea> getAll() {
        return aerolineaRepository.findAll();
    }

    public Optional<Aerolinea> getById(Integer id) {
        return aerolineaRepository.findById(id);
    }

    public Optional<Aerolinea> update(Integer id, Aerolinea aerolinea) {
        if (aerolineaRepository.findById(id).isEmpty()) {
            return Optional.empty();
        }
        validar(aerolinea);
        aerolinea.setId(id);
        return Optional.of(aerolineaRepository.update(aerolinea));
    }

    private void validar(Aerolinea aerolinea) {
        Utilidades.requerido(aerolinea.getNombre(), "nombre");
        if (aerolinea.getHorasCheckin() == null || aerolinea.getHorasCheckin() <= 0) {
            throw new IllegalArgumentException("horasCheckin debe ser mayor que cero");
        }
    }
}
