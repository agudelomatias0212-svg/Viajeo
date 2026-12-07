package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.viajeo.models.Servicio;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;

@Repository
public class ServicioRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public Servicio create(Servicio servicio) {
        entityManager.persist(servicio);
        return servicio;
    }

    @Transactional
    public List<Servicio> findAll() {
        Query query = entityManager.createNativeQuery("SELECT * FROM servicios ORDER BY id", Servicio.class);
        return query.getResultList();
    }

    @Transactional
    public Optional<Servicio> findById(Integer id) {
        Query query = entityManager.createNativeQuery("SELECT * FROM servicios WHERE id = :id", Servicio.class);
        query.setParameter("id", id);
        try {
            Servicio servicio = (Servicio) query.getSingleResult();
            return Optional.of(servicio);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Transactional
    public List<Servicio> findByIdViaje(Integer idViaje) {
        Query query = entityManager.createNativeQuery("SELECT * FROM servicios WHERE viaje_id = :idViaje ORDER BY id", Servicio.class);
        query.setParameter("idViaje", idViaje);
        return query.getResultList();
    }

    // merge actualiza la fila que tiene el mismo id del objeto
    @Transactional
    public Servicio update(Servicio servicio) {
        return entityManager.merge(servicio);
    }

    @Transactional
    public boolean delete(Integer id) {
        Query query = entityManager.createNativeQuery("DELETE FROM servicios WHERE id = :id");
        query.setParameter("id", id);
        int deleted = query.executeUpdate();
        return deleted > 0;
    }
}
