package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.viajeo.models.Proveedor;

public interface ProveedorRepository extends JpaRepository<Proveedor, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    Optional<Proveedor> findByNombreIgnoreCase(String nombre);

    List<Proveedor> findAllByOrderByNombreAsc();

    List<Proveedor> findByActivoTrueOrderByNombreAsc();
}
