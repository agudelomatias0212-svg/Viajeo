package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.viajeo.models.Tarea;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;

@Repository
public class TareaRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public Tarea create(Tarea tarea) {
        entityManager.persist(tarea);
        return tarea;
    }

    @Transactional
    public List<Tarea> findAll() {
        Query query = entityManager.createNativeQuery("SELECT * FROM tareas ORDER BY id", Tarea.class);
        return query.getResultList();
    }

    @Transactional
    public Optional<Tarea> findById(Integer id) {
        Query query = entityManager.createNativeQuery("SELECT * FROM tareas WHERE id = :id", Tarea.class);
        query.setParameter("id", id);
        try {
            Tarea tarea = (Tarea) query.getSingleResult();
            return Optional.of(tarea);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Transactional
    public Optional<Tarea> findByClaveOrigen(String claveOrigen) {
        Query query = entityManager.createNativeQuery("SELECT * FROM tareas WHERE clave_origen = :claveOrigen", Tarea.class);
        query.setParameter("claveOrigen", claveOrigen);
        try {
            Tarea tarea = (Tarea) query.getSingleResult();
            return Optional.of(tarea);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Transactional
    public List<Tarea> findByIdViaje(Integer idViaje) {
        Query query = entityManager.createNativeQuery("SELECT * FROM tareas WHERE viaje_id = :idViaje ORDER BY vence_en", Tarea.class);
        query.setParameter("idViaje", idViaje);
        return query.getResultList();
    }

    @Transactional
    public List<Tarea> findByEstado(String estado) {
        Query query = entityManager.createNativeQuery("SELECT * FROM tareas WHERE estado = :estado ORDER BY vence_en", Tarea.class);
        query.setParameter("estado", estado);
        return query.getResultList();
    }

    // merge actualiza la fila que tiene el mismo id del objeto
    @Transactional
    public Tarea update(Tarea tarea) {
        return entityManager.merge(tarea);
    }

    @Transactional
    public boolean delete(Integer id) {
        Query query = entityManager.createNativeQuery("DELETE FROM tareas WHERE id = :id");
        query.setParameter("id", id);
        int deleted = query.executeUpdate();
        return deleted > 0;
    }
}
