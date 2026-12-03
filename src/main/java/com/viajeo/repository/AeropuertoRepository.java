package com.viajeo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.viajeo.models.Aeropuerto;

/** La llave de Aeropuerto es su código IATA (String). */
public interface AeropuertoRepository extends JpaRepository<Aeropuerto, String> {
}
