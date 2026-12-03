package com.viajeo.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.viajeo.models.ReglaTarea;
import com.viajeo.models.enums.TipoTarea;

public interface ReglaTareaRepository extends JpaRepository<ReglaTarea, Long> {

    Optional<ReglaTarea> findByTipoTarea(TipoTarea tipoTarea);

    boolean existsByTipoTarea(TipoTarea tipoTarea);
}
