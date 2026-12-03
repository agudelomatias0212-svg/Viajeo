package com.viajeo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.viajeo.models.Viaje;
import com.viajeo.models.enums.EstadoViaje;

public interface ViajeRepository extends JpaRepository<Viaje, Long> {

    List<Viaje> findByClienteId(Long clienteId);

    List<Viaje> findByEstado(EstadoViaje estado);

    List<Viaje> findByAsesorId(Long asesorId);
}
