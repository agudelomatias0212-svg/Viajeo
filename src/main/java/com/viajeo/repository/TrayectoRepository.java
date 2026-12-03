package com.viajeo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.viajeo.models.Trayecto;

public interface TrayectoRepository extends JpaRepository<Trayecto, Long> {

    List<Trayecto> findByServicioIdOrderByOrdenAsc(Long servicioId);
}
