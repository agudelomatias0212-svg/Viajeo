package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.viajeo.models.Pasajero;
import com.viajeo.models.enums.TipoDocumento;

public interface PasajeroRepository extends JpaRepository<Pasajero, Long> {

    Optional<Pasajero> findByTipoDocumentoAndNumeroDocumento(TipoDocumento tipoDocumento, String numeroDocumento);

    /** Para buscar un pasajero antes de crearlo y no duplicarlo. */
    List<Pasajero> findByNumeroDocumento(String numeroDocumento);

    Optional<Pasajero> findByClienteId(Long clienteId);

    List<Pasajero> findAllByOrderByNombresAscApellidosAsc();
}
