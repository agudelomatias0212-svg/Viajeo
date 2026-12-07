package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.viajeo.models.Trayecto;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;

@Repository
public class TrayectoRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public Trayecto create(Trayecto trayecto) {
        entityManager.persist(trayecto);
        return trayecto;
    }

    @Transactional
    public List<Trayecto> findAll() {
        Query query = entityManager.createNativeQuery("SELECT * FROM trayectos ORDER BY id", Trayecto.class);
        return query.getResultList();
    }

    @Transactional
    public Optional<Trayecto> findById(Integer id) {
        Query query = entityManager.createNativeQuery("SELECT * FROM trayectos WHERE id = :id", Trayecto.class);
        query.setParameter("id", id);
        try {
            Trayecto trayecto = (Trayecto) query.getSingleResult();
            return Optional.of(trayecto);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Transactional
    public List<Trayecto> findByIdServicio(Integer idServicio) {
        Query query = entityManager.createNativeQuery("SELECT * FROM trayectos WHERE servicio_id = :idServicio ORDER BY orden", Trayecto.class);
        query.setParameter("idServicio", idServicio);
        return query.getResultList();
    }

    // merge actualiza la fila que tiene el mismo id del objeto
    @Transactional
    public Trayecto update(Trayecto trayecto) {
        return entityManager.merge(trayecto);
    }

    @Transactional
    public boolean delete(Integer id) {
        Query query = entityManager.createNativeQuery("DELETE FROM trayectos WHERE id = :id");
        query.setParameter("id", id);
        int deleted = query.executeUpdate();
        return deleted > 0;
    }
}
