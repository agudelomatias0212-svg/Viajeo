package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.viajeo.models.Usuario;
import com.viajeo.models.enums.Rol;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByRol(Rol rol);

    long countByRolAndActivoTrue(Rol rol);

    List<Usuario> findAllByOrderByNombresAscApellidosAsc();

    List<Usuario> findByActivoOrderByNombresAscApellidosAsc(boolean activo);
}
