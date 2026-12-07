package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.viajeo.models.AutorizacionDatos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;

@Repository
public class AutorizacionDatosRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public AutorizacionDatos create(AutorizacionDatos autorizacionDatos) {
        entityManager.persist(autorizacionDatos);
        return autorizacionDatos;
    }

    @Transactional
    public List<AutorizacionDatos> findAll() {
        Query query = entityManager.createNativeQuery("SELECT * FROM autorizaciones_datos ORDER BY id", AutorizacionDatos.class);
        return query.getResultList();
    }

    @Transactional
    public Optional<AutorizacionDatos> findById(Integer id) {
        Query query = entityManager.createNativeQuery("SELECT * FROM autorizaciones_datos WHERE id = :id", AutorizacionDatos.class);
        query.setParameter("id", id);
        try {
            AutorizacionDatos autorizacionDatos = (AutorizacionDatos) query.getSingleResult();
            return Optional.of(autorizacionDatos);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Transactional
    public List<AutorizacionDatos> findByIdCliente(Integer idCliente) {
        Query query = entityManager.createNativeQuery("SELECT * FROM autorizaciones_datos WHERE cliente_id = :idCliente ORDER BY id", AutorizacionDatos.class);
        query.setParameter("idCliente", idCliente);
        return query.getResultList();
    }

    // merge actualiza la fila que tiene el mismo id del objeto
    @Transactional
    public AutorizacionDatos update(AutorizacionDatos autorizacionDatos) {
        return entityManager.merge(autorizacionDatos);
    }

    @Transactional
    public boolean delete(Integer id) {
        Query query = entityManager.createNativeQuery("DELETE FROM autorizaciones_datos WHERE id = :id");
        query.setParameter("id", id);
        int deleted = query.executeUpdate();
        return deleted > 0;
    }
}
