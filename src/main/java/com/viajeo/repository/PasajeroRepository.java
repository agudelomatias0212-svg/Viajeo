package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.viajeo.models.Pasajero;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;

@Repository
public class PasajeroRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public Pasajero create(Pasajero pasajero) {
        entityManager.persist(pasajero);
        return pasajero;
    }

    @Transactional
    public List<Pasajero> findAll() {
        Query query = entityManager.createNativeQuery("SELECT * FROM pasajeros ORDER BY id", Pasajero.class);
        return query.getResultList();
    }

    @Transactional
    public Optional<Pasajero> findById(Integer id) {
        Query query = entityManager.createNativeQuery("SELECT * FROM pasajeros WHERE id = :id", Pasajero.class);
        query.setParameter("id", id);
        try {
            Pasajero pasajero = (Pasajero) query.getSingleResult();
            return Optional.of(pasajero);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Transactional
    public List<Pasajero> findByNumeroDocumento(String numeroDocumento) {
        Query query = entityManager.createNativeQuery("SELECT * FROM pasajeros WHERE numero_documento = :numeroDocumento ORDER BY id", Pasajero.class);
        query.setParameter("numeroDocumento", numeroDocumento);
        return query.getResultList();
    }

    // merge actualiza la fila que tiene el mismo id del objeto
    @Transactional
    public Pasajero update(Pasajero pasajero) {
        return entityManager.merge(pasajero);
    }

    @Transactional
    public boolean delete(Integer id) {
        Query query = entityManager.createNativeQuery("DELETE FROM pasajeros WHERE id = :id");
        query.setParameter("id", id);
        int deleted = query.executeUpdate();
        return deleted > 0;
    }
}
