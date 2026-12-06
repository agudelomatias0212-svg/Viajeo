package com.viajeo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.viajeo.models.Aeropuerto;

/** La llave de Aeropuerto es su código IATA (String). */
public interface AeropuertoRepository extends JpaRepository<Aeropuerto, String> {

    List<Aeropuerto> findAllByOrderByPaisAscCiudadAsc();
}
