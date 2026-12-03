package com.viajeo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.viajeo.models.Servicio;

public interface ServicioRepository extends JpaRepository<Servicio, Long> {

    List<Servicio> findByViajeId(Long viajeId);
}
