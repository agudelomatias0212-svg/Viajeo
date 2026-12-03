package com.viajeo.repository;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.viajeo.models.SegmentoVuelo;

public interface SegmentoVueloRepository extends JpaRepository<SegmentoVuelo, Long> {

    /** Vuelos que salen en un rango de tiempo (tablero "viajan hoy", RF22). */
    List<SegmentoVuelo> findBySalidaUtcBetween(Instant desde, Instant hasta);

    /** Vuelos que llegan en un rango de tiempo (tablero "viajan hoy", RF22). */
    List<SegmentoVuelo> findByLlegadaUtcBetween(Instant desde, Instant hasta);
}
