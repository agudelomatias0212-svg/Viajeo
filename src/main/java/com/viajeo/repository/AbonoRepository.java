package com.viajeo.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.viajeo.models.Abono;

public interface AbonoRepository extends JpaRepository<Abono, Long> {

    List<Abono> findByViajeIdOrderByFechaAsc(Long viajeId);

    /** Suma de los abonos de un viaje (0 si no tiene). */
    @Query("SELECT COALESCE(SUM(a.valor), 0) FROM Abono a WHERE a.viaje.id = :viajeId")
    BigDecimal sumarPorViaje(@Param("viajeId") Long viajeId);
}
