package com.viajeo.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.viajeo.models.Usuario;
import com.viajeo.repository.UsuarioRepository;

@Service
public class UsuarioService {
    private static final List<String> ROLES = List.of("ADMINISTRADOR", "ASESOR");

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Registro: la contraseña se guarda encriptada con BCrypt y el rol siempre empieza en ASESOR.
    public Usuario create(Usuario usuario) {
        validar(usuario);
        validarContrasena(usuario.getContrasena());
        usuario.setEmail(usuario.getEmail().trim().toLowerCase());
        if (usuarioRepository.findByEmail(usuario.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Ya existe un usuario con ese email");
        }
        usuario.setId(null);
        usuario.setContrasena(passwordEncoder.encode(usuario.getContrasena()));
        usuario.setRol("ASESOR");
        usuario.setActivo(true);
        usuario.setFechaCreacion(Utilidades.ahora());
        return usuarioRepository.create(usuario);
    }

    // Login: devuelve el usuario solo si el email existe y la contraseña coincide con la encriptada.
    public Optional<Usuario> login(String email, String contrasena) {
        if (Utilidades.vacio(email) || Utilidades.vacio(contrasena)) {
            return Optional.empty();
        }
        Optional<Usuario> optionalUsuario = usuarioRepository.findByEmail(email.trim().toLowerCase());
        if (optionalUsuario.isPresent() && passwordEncoder.matches(contrasena, optionalUsuario.get().getContrasena())) {
            return optionalUsuario;
        }
        return Optional.empty();
    }

    public List<Usuario> getAll() {
        return usuarioRepository.findAll();
    }

    public Optional<Usuario> getById(Integer id) {
        return usuarioRepository.findById(id);
    }

    public Optional<Usuario> update(Integer id, Usuario usuario) {
        Optional<Usuario> optionalActual = usuarioRepository.findById(id);
        if (optionalActual.isEmpty()) {
            return Optional.empty();
        }
        Usuario actual = optionalActual.get();
        validar(usuario);
        usuario.setEmail(usuario.getEmail().trim().toLowerCase());
        Optional<Usuario> conEseEmail = usuarioRepository.findByEmail(usuario.getEmail());
        if (conEseEmail.isPresent() && !conEseEmail.get().getId().equals(id)) {
            throw new IllegalArgumentException("Ya existe un usuario con ese email");
        }
        if (usuario.getRol() == null) {
            usuario.setRol(actual.getRol());
        }
        Utilidades.opcion(usuario.getRol(), "rol", ROLES);
        if (usuario.getActivo() == null) {
            usuario.setActivo(actual.getActivo());
        }
        // Si no envían contraseña nueva se conserva la que ya estaba encriptada.
        if (Utilidades.vacio(usuario.getContrasena())) {
            usuario.setContrasena(actual.getContrasena());
        } else {
            validarContrasena(usuario.getContrasena());
            usuario.setContrasena(passwordEncoder.encode(usuario.getContrasena()));
        }
        usuario.setId(id);
        usuario.setFechaCreacion(actual.getFechaCreacion());
        return Optional.of(usuarioRepository.update(usuario));
    }

    public boolean delete(Integer id) {
        return usuarioRepository.delete(id);
    }

    private void validar(Usuario usuario) {
        Utilidades.requerido(usuario.getNombres(), "nombres");
        Utilidades.requerido(usuario.getApellidos(), "apellidos");
        Utilidades.requerido(usuario.getEmail(), "email");
        if (!usuario.getEmail().contains("@")) {
            throw new IllegalArgumentException("El email no es válido");
        }
    }

    // BCrypt solo usa los primeros 72 caracteres, por eso se limita el largo.
    private void validarContrasena(String contrasena) {
        if (contrasena == null || contrasena.length() < 8 || contrasena.length() > 60) {
            throw new IllegalArgumentException("La contraseña debe tener entre 8 y 60 caracteres");
        }
    }
}
