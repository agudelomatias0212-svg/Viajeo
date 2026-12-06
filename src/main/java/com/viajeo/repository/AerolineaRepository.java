package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.viajeo.models.Aerolinea;

public interface AerolineaRepository extends JpaRepository<Aerolinea, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    Optional<Aerolinea> findByNombreIgnoreCase(String nombre);

    Optional<Aerolinea> findByCodigoIata(String codigoIata);

    List<Aerolinea> findAllByOrderByNombreAsc();

    List<Aerolinea> findByActivaTrueOrderByNombreAsc();
}
