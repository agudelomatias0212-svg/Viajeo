package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.viajeo.models.Proveedor;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;

@Repository
public class ProveedorRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public Proveedor create(Proveedor proveedor) {
        entityManager.persist(proveedor);
        return proveedor;
    }

    @Transactional
    public List<Proveedor> findAll() {
        Query query = entityManager.createNativeQuery("SELECT * FROM proveedores ORDER BY id", Proveedor.class);
        return query.getResultList();
    }

    @Transactional
    public Optional<Proveedor> findById(Integer id) {
        Query query = entityManager.createNativeQuery("SELECT * FROM proveedores WHERE id = :id", Proveedor.class);
        query.setParameter("id", id);
        try {
            Proveedor proveedor = (Proveedor) query.getSingleResult();
            return Optional.of(proveedor);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    // merge actualiza la fila que tiene el mismo id del objeto
    @Transactional
    public Proveedor update(Proveedor proveedor) {
        return entityManager.merge(proveedor);
    }

    @Transactional
    public boolean delete(Integer id) {
        Query query = entityManager.createNativeQuery("DELETE FROM proveedores WHERE id = :id");
        query.setParameter("id", id);
        int deleted = query.executeUpdate();
        return deleted > 0;
    }
}
