package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.viajeo.models.ReglaTarea;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;

@Repository
public class ReglaTareaRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public ReglaTarea create(ReglaTarea reglaTarea) {
        entityManager.persist(reglaTarea);
        return reglaTarea;
    }

    @Transactional
    public List<ReglaTarea> findAll() {
        Query query = entityManager.createNativeQuery("SELECT * FROM reglas_tarea ORDER BY id", ReglaTarea.class);
        return query.getResultList();
    }

    @Transactional
    public Optional<ReglaTarea> findById(Integer id) {
        Query query = entityManager.createNativeQuery("SELECT * FROM reglas_tarea WHERE id = :id", ReglaTarea.class);
        query.setParameter("id", id);
        try {
            ReglaTarea reglaTarea = (ReglaTarea) query.getSingleResult();
            return Optional.of(reglaTarea);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Transactional
    public Optional<ReglaTarea> findByTipoTarea(String tipoTarea) {
        Query query = entityManager.createNativeQuery("SELECT * FROM reglas_tarea WHERE tipo_tarea = :tipoTarea", ReglaTarea.class);
        query.setParameter("tipoTarea", tipoTarea);
        try {
            ReglaTarea reglaTarea = (ReglaTarea) query.getSingleResult();
            return Optional.of(reglaTarea);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    // merge actualiza la fila que tiene el mismo id del objeto
    @Transactional
    public ReglaTarea update(ReglaTarea reglaTarea) {
        return entityManager.merge(reglaTarea);
    }

    @Transactional
    public boolean delete(Integer id) {
        Query query = entityManager.createNativeQuery("DELETE FROM reglas_tarea WHERE id = :id");
        query.setParameter("id", id);
        int deleted = query.executeUpdate();
        return deleted > 0;
    }
}
