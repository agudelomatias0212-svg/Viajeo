package com.viajeo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.viajeo.models.AutorizacionDatos;

public interface AutorizacionDatosRepository extends JpaRepository<AutorizacionDatos, Long> {

    List<AutorizacionDatos> findByClienteIdOrderByFechaHoraDesc(Long clienteId);
}
