package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.viajeo.models.Aeropuerto;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;

@Repository
public class AeropuertoRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public Aeropuerto create(Aeropuerto aeropuerto) {
        entityManager.persist(aeropuerto);
        return aeropuerto;
    }

    @Transactional
    public List<Aeropuerto> findAll() {
        Query query = entityManager.createNativeQuery("SELECT * FROM aeropuertos ORDER BY codigo_iata", Aeropuerto.class);
        return query.getResultList();
    }

    @Transactional
    public Optional<Aeropuerto> findById(String codigoIata) {
        Query query = entityManager.createNativeQuery("SELECT * FROM aeropuertos WHERE codigo_iata = :id", Aeropuerto.class);
        query.setParameter("id", codigoIata);
        try {
            Aeropuerto aeropuerto = (Aeropuerto) query.getSingleResult();
            return Optional.of(aeropuerto);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    // merge actualiza la fila que tiene el mismo id del objeto
    @Transactional
    public Aeropuerto update(Aeropuerto aeropuerto) {
        return entityManager.merge(aeropuerto);
    }

    @Transactional
    public boolean delete(String codigoIata) {
        Query query = entityManager.createNativeQuery("DELETE FROM aeropuertos WHERE codigo_iata = :id");
        query.setParameter("id", codigoIata);
        int deleted = query.executeUpdate();
        return deleted > 0;
    }
}
