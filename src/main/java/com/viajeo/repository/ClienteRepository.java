package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.viajeo.models.Cliente;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    Optional<Cliente> findByTelefono(String telefono);

    boolean existsByTelefono(String telefono);

    List<Cliente> findAllByOrderByNombresAscApellidosAsc();

    /** Búsqueda por nombre, apellido o teléfono (RF6). */
    @Query("""
            SELECT c FROM Cliente c
            WHERE LOWER(c.nombres) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(c.apellidos) LIKE LOWER(CONCAT('%', :q, '%'))
               OR c.telefono LIKE CONCAT('%', :q, '%')
            ORDER BY c.nombres, c.apellidos
            """)
    List<Cliente> buscar(@Param("q") String q);
}
