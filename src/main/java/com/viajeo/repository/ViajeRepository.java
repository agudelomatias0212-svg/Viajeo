package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.viajeo.models.Viaje;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;

@Repository
public class ViajeRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public Viaje create(Viaje viaje) {
        entityManager.persist(viaje);
        return viaje;
    }

    @Transactional
    public List<Viaje> findAll() {
        Query query = entityManager.createNativeQuery("SELECT * FROM viajes ORDER BY id", Viaje.class);
        return query.getResultList();
    }

    @Transactional
    public Optional<Viaje> findById(Integer id) {
        Query query = entityManager.createNativeQuery("SELECT * FROM viajes WHERE id = :id", Viaje.class);
        query.setParameter("id", id);
        try {
            Viaje viaje = (Viaje) query.getSingleResult();
            return Optional.of(viaje);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Transactional
    public List<Viaje> findByIdCliente(Integer idCliente) {
        Query query = entityManager.createNativeQuery("SELECT * FROM viajes WHERE cliente_id = :idCliente ORDER BY id", Viaje.class);
        query.setParameter("idCliente", idCliente);
        return query.getResultList();
    }

    @Transactional
    public List<Viaje> findByEstado(String estado) {
        Query query = entityManager.createNativeQuery("SELECT * FROM viajes WHERE estado = :estado ORDER BY id", Viaje.class);
        query.setParameter("estado", estado);
        return query.getResultList();
    }

    // merge actualiza la fila que tiene el mismo id del objeto
    @Transactional
    public Viaje update(Viaje viaje) {
        return entityManager.merge(viaje);
    }

    @Transactional
    public boolean delete(Integer id) {
        Query query = entityManager.createNativeQuery("DELETE FROM viajes WHERE id = :id");
        query.setParameter("id", id);
        int deleted = query.executeUpdate();
        return deleted > 0;
    }
}
