package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.viajeo.models.ViajePasajero;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;

@Repository
public class ViajePasajeroRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public ViajePasajero create(ViajePasajero viajePasajero) {
        entityManager.persist(viajePasajero);
        return viajePasajero;
    }

    @Transactional
    public List<ViajePasajero> findAll() {
        Query query = entityManager.createNativeQuery("SELECT * FROM viaje_pasajero ORDER BY id", ViajePasajero.class);
        return query.getResultList();
    }

    @Transactional
    public Optional<ViajePasajero> findById(Integer id) {
        Query query = entityManager.createNativeQuery("SELECT * FROM viaje_pasajero WHERE id = :id", ViajePasajero.class);
        query.setParameter("id", id);
        try {
            ViajePasajero viajePasajero = (ViajePasajero) query.getSingleResult();
            return Optional.of(viajePasajero);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Transactional
    public List<ViajePasajero> findByIdViaje(Integer idViaje) {
        Query query = entityManager.createNativeQuery("SELECT * FROM viaje_pasajero WHERE viaje_id = :idViaje ORDER BY id", ViajePasajero.class);
        query.setParameter("idViaje", idViaje);
        return query.getResultList();
    }

    @Transactional
    public List<ViajePasajero> findByIdPasajero(Integer idPasajero) {
        Query query = entityManager.createNativeQuery("SELECT * FROM viaje_pasajero WHERE pasajero_id = :idPasajero ORDER BY id", ViajePasajero.class);
        query.setParameter("idPasajero", idPasajero);
        return query.getResultList();
    }

    // merge actualiza la fila que tiene el mismo id del objeto
    @Transactional
    public ViajePasajero update(ViajePasajero viajePasajero) {
        return entityManager.merge(viajePasajero);
    }

    @Transactional
    public boolean delete(Integer id) {
        Query query = entityManager.createNativeQuery("DELETE FROM viaje_pasajero WHERE id = :id");
        query.setParameter("id", id);
        int deleted = query.executeUpdate();
        return deleted > 0;
    }
}
