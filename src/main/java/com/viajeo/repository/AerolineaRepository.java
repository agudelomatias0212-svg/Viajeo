package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.viajeo.models.Aerolinea;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;

@Repository
public class AerolineaRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public Aerolinea create(Aerolinea aerolinea) {
        entityManager.persist(aerolinea);
        return aerolinea;
    }

    @Transactional
    public List<Aerolinea> findAll() {
        Query query = entityManager.createNativeQuery("SELECT * FROM aerolineas ORDER BY id", Aerolinea.class);
        return query.getResultList();
    }

    @Transactional
    public Optional<Aerolinea> findById(Integer id) {
        Query query = entityManager.createNativeQuery("SELECT * FROM aerolineas WHERE id = :id", Aerolinea.class);
        query.setParameter("id", id);
        try {
            Aerolinea aerolinea = (Aerolinea) query.getSingleResult();
            return Optional.of(aerolinea);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    // merge actualiza la fila que tiene el mismo id del objeto
    @Transactional
    public Aerolinea update(Aerolinea aerolinea) {
        return entityManager.merge(aerolinea);
    }

    @Transactional
    public boolean delete(Integer id) {
        Query query = entityManager.createNativeQuery("DELETE FROM aerolineas WHERE id = :id");
        query.setParameter("id", id);
        int deleted = query.executeUpdate();
        return deleted > 0;
    }
}
