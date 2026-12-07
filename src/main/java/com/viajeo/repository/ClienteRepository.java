package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.viajeo.models.Cliente;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;

@Repository
public class ClienteRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public Cliente create(Cliente cliente) {
        entityManager.persist(cliente);
        return cliente;
    }

    @Transactional
    public List<Cliente> findAll() {
        Query query = entityManager.createNativeQuery("SELECT * FROM clientes ORDER BY id", Cliente.class);
        return query.getResultList();
    }

    @Transactional
    public Optional<Cliente> findById(Integer id) {
        Query query = entityManager.createNativeQuery("SELECT * FROM clientes WHERE id = :id", Cliente.class);
        query.setParameter("id", id);
        try {
            Cliente cliente = (Cliente) query.getSingleResult();
            return Optional.of(cliente);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Transactional
    public Optional<Cliente> findByTelefono(String telefono) {
        Query query = entityManager.createNativeQuery("SELECT * FROM clientes WHERE telefono = :telefono", Cliente.class);
        query.setParameter("telefono", telefono);
        try {
            Cliente cliente = (Cliente) query.getSingleResult();
            return Optional.of(cliente);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    // merge actualiza la fila que tiene el mismo id del objeto
    @Transactional
    public Cliente update(Cliente cliente) {
        return entityManager.merge(cliente);
    }

    @Transactional
    public boolean delete(Integer id) {
        Query query = entityManager.createNativeQuery("DELETE FROM clientes WHERE id = :id");
        query.setParameter("id", id);
        int deleted = query.executeUpdate();
        return deleted > 0;
    }
}
