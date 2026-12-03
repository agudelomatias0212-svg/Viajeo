package com.viajeo.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.viajeo.models.Pasajero;
import com.viajeo.models.enums.TipoDocumento;

public interface PasajeroRepository extends JpaRepository<Pasajero, Long> {

    Optional<Pasajero> findByTipoDocumentoAndNumeroDocumento(TipoDocumento tipoDocumento, String numeroDocumento);

    boolean existsByTipoDocumentoAndNumeroDocumento(TipoDocumento tipoDocumento, String numeroDocumento);

    boolean existsByClienteId(Long clienteId);
}
