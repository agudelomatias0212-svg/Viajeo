package com.viajeo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.viajeo.models.Aerolinea;

public interface AerolineaRepository extends JpaRepository<Aerolinea, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    List<Aerolinea> findByActivaTrueOrderByNombreAsc();
}
