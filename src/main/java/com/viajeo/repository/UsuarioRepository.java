package com.viajeo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.viajeo.models.Usuario;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;

@Repository
public class UsuarioRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public Usuario create(Usuario usuario) {
        entityManager.persist(usuario);
        return usuario;
    }

    @Transactional
    public List<Usuario> findAll() {
        Query query = entityManager.createNativeQuery("SELECT * FROM usuarios ORDER BY id", Usuario.class);
        return query.getResultList();
    }

    @Transactional
    public Optional<Usuario> findById(Integer id) {
        Query query = entityManager.createNativeQuery("SELECT * FROM usuarios WHERE id = :id", Usuario.class);
        query.setParameter("id", id);
        try {
            Usuario usuario = (Usuario) query.getSingleResult();
            return Optional.of(usuario);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Transactional
    public Optional<Usuario> findByEmail(String email) {
        Query query = entityManager.createNativeQuery("SELECT * FROM usuarios WHERE email = :email", Usuario.class);
        query.setParameter("email", email);
        try {
            Usuario usuario = (Usuario) query.getSingleResult();
            return Optional.of(usuario);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    // merge actualiza la fila que tiene el mismo id del objeto
    @Transactional
    public Usuario update(Usuario usuario) {
        return entityManager.merge(usuario);
    }

    @Transactional
    public boolean delete(Integer id) {
        Query query = entityManager.createNativeQuery("DELETE FROM usuarios WHERE id = :id");
        query.setParameter("id", id);
        int deleted = query.executeUpdate();
        return deleted > 0;
    }
}
