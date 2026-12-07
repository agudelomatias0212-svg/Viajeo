package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.viajeo.models.SegmentoVuelo;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;

@Repository
public class SegmentoVueloRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public SegmentoVuelo create(SegmentoVuelo segmentoVuelo) {
        entityManager.persist(segmentoVuelo);
        return segmentoVuelo;
    }

    @Transactional
    public List<SegmentoVuelo> findAll() {
        Query query = entityManager.createNativeQuery("SELECT * FROM segmentos_vuelo ORDER BY id", SegmentoVuelo.class);
        return query.getResultList();
    }

    @Transactional
    public Optional<SegmentoVuelo> findById(Integer id) {
        Query query = entityManager.createNativeQuery("SELECT * FROM segmentos_vuelo WHERE id = :id", SegmentoVuelo.class);
        query.setParameter("id", id);
        try {
            SegmentoVuelo segmentoVuelo = (SegmentoVuelo) query.getSingleResult();
            return Optional.of(segmentoVuelo);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Transactional
    public List<SegmentoVuelo> findByIdTrayecto(Integer idTrayecto) {
        Query query = entityManager.createNativeQuery("SELECT * FROM segmentos_vuelo WHERE trayecto_id = :idTrayecto ORDER BY orden", SegmentoVuelo.class);
        query.setParameter("idTrayecto", idTrayecto);
        return query.getResultList();
    }

    // merge actualiza la fila que tiene el mismo id del objeto
    @Transactional
    public SegmentoVuelo update(SegmentoVuelo segmentoVuelo) {
        return entityManager.merge(segmentoVuelo);
    }

    @Transactional
    public boolean delete(Integer id) {
        Query query = entityManager.createNativeQuery("DELETE FROM segmentos_vuelo WHERE id = :id");
        query.setParameter("id", id);
        int deleted = query.executeUpdate();
        return deleted > 0;
    }
}
