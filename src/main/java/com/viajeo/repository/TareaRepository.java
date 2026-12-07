package com.viajeo.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.viajeo.models.Tarea;
import com.viajeo.models.enums.EstadoTarea;
import com.viajeo.models.enums.OrigenTarea;

public interface TareaRepository extends JpaRepository<Tarea, Long> {

    /** Clave única de las automáticas (idempotencia del motor). */
    Optional<Tarea> findByClaveOrigen(String claveOrigen);

    List<Tarea> findByResponsableIdAndEstadoOrderByVenceEnAsc(Long responsableId, EstadoTarea estado);

    List<Tarea> findByEstadoOrderByVenceEnAsc(EstadoTarea estado);

    /** Pendientes que vencen antes de un instante (vencidas o próximas). */
    List<Tarea> findByEstadoAndVenceEnBeforeOrderByVenceEnAsc(EstadoTarea estado, Instant limite);

    List<Tarea> findByResponsableIdAndEstadoAndVenceEnBeforeOrderByVenceEnAsc(Long responsableId, EstadoTarea estado, Instant limite);

    List<Tarea> findByViajeIdOrderByVenceEnAsc(Long viajeId);

    List<Tarea> findByViajeIdAndEstado(Long viajeId, EstadoTarea estado);

    List<Tarea> findByViajeIdAndOrigenAndEstado(Long viajeId, OrigenTarea origen, EstadoTarea estado);
}
