package com.viajeo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.viajeo.models.Proveedor;

public interface ProveedorRepository extends JpaRepository<Proveedor, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    List<Proveedor> findByActivoTrueOrderByNombreAsc();
}
