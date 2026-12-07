package com.viajeo.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.ReglaTarea;
import com.viajeo.repository.ReglaTareaRepository;

// Reglas de las tareas automáticas: cuánto antes o después del evento vence cada tarea.
@Service
public class ReglaTareaService {
    private static final List<String> UNIDADES = List.of("HORAS", "DIAS");

    private final ReglaTareaRepository reglaTareaRepository;

    @Autowired
    public ReglaTareaService(ReglaTareaRepository reglaTareaRepository) {
        this.reglaTareaRepository = reglaTareaRepository;
    }

    public List<ReglaTarea> getAll() {
        return reglaTareaRepository.findAll();
    }

    public Optional<ReglaTarea> getById(Integer id) {
        return reglaTareaRepository.findById(id);
    }

    // Solo se cambia el tiempo y si está activa; el tipo de tarea de la regla no se modifica.
    public Optional<ReglaTarea> update(Integer id, ReglaTarea regla) {
        Optional<ReglaTarea> optionalActual = reglaTareaRepository.findById(id);
        if (optionalActual.isEmpty()) {
            return Optional.empty();
        }
        Utilidades.requerido(regla.getDesplazamiento(), "desplazamiento");
        Utilidades.opcion(regla.getUnidad(), "unidad", UNIDADES);
        regla.setId(id);
        regla.setTipoTarea(optionalActual.get().getTipoTarea());
        return Optional.of(reglaTareaRepository.update(regla));
    }
}
