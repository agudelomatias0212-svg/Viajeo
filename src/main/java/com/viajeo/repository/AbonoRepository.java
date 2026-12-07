package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.viajeo.models.Abono;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;

@Repository
public class AbonoRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public Abono create(Abono abono) {
        entityManager.persist(abono);
        return abono;
    }

    @Transactional
    public List<Abono> findAll() {
        Query query = entityManager.createNativeQuery("SELECT * FROM abonos ORDER BY id", Abono.class);
        return query.getResultList();
    }

    @Transactional
    public Optional<Abono> findById(Integer id) {
        Query query = entityManager.createNativeQuery("SELECT * FROM abonos WHERE id = :id", Abono.class);
        query.setParameter("id", id);
        try {
            Abono abono = (Abono) query.getSingleResult();
            return Optional.of(abono);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Transactional
    public List<Abono> findByIdViaje(Integer idViaje) {
        Query query = entityManager.createNativeQuery("SELECT * FROM abonos WHERE viaje_id = :idViaje ORDER BY id", Abono.class);
        query.setParameter("idViaje", idViaje);
        return query.getResultList();
    }

    // merge actualiza la fila que tiene el mismo id del objeto
    @Transactional
    public Abono update(Abono abono) {
        return entityManager.merge(abono);
    }

    @Transactional
    public boolean delete(Integer id) {
        Query query = entityManager.createNativeQuery("DELETE FROM abonos WHERE id = :id");
        query.setParameter("id", id);
        int deleted = query.executeUpdate();
        return deleted > 0;
    }
}
