package com.viajeo.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.viajeo.models.Usuario;
import com.viajeo.service.UsuarioService;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    @Autowired
    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    // Registro
    @PostMapping("/registro")
    public ResponseEntity<?> registro(@RequestBody Usuario usuario) {
        try {
            Usuario createdUsuario = usuarioService.create(usuario);
            return ResponseEntity.ok(new UsuarioResponse(createdUsuario));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Login
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest) {
        Optional<Usuario> optionalUsuario = usuarioService.login(loginRequest.getEmail(), loginRequest.getContrasena());
        if (optionalUsuario.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Credenciales inválidas");
        }
        Usuario usuario = optionalUsuario.get();
        if (!usuario.getActivo()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("El usuario está inactivo");
        }
        return ResponseEntity.ok(new LoginResponse(usuario.getId(), usuario.getEmail(), usuario.getRol()));
    }

    // Read (All)
    @GetMapping
    public ResponseEntity<?> getAll() {
        List<UsuarioResponse> usuarios = new ArrayList<>();
        for (Usuario usuario : usuarioService.getAll()) {
            usuarios.add(new UsuarioResponse(usuario));
        }
        return ResponseEntity.ok(usuarios);
    }

    // Read (By ID)
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        Optional<Usuario> optionalUsuario = usuarioService.getById(id);
        if (optionalUsuario.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(new UsuarioResponse(optionalUsuario.get()));
    }

    // Update
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Integer id, @RequestBody Usuario usuario) {
        try {
            Optional<Usuario> optionalUsuario = usuarioService.update(id, usuario);
            if (optionalUsuario.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(new UsuarioResponse(optionalUsuario.get()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // Delete
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Integer id) {
        boolean deleted = usuarioService.delete(id);
        return deleted ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }

    // Inner class for login request
    public static class LoginRequest {
        private String email;
        private String contrasena;

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getContrasena() {
            return contrasena;
        }

        public void setContrasena(String contrasena) {
            this.contrasena = contrasena;
        }
    }

    // Inner class for login response
    public static class LoginResponse {
        private Integer id;
        private String email;
        private String rol;

        public LoginResponse(Integer id, String email, String rol) {
            this.id = id;
            this.email = email;
            this.rol = rol;
        }

        public Integer getId() {
            return id;
        }

        public String getEmail() {
            return email;
        }

        public String getRol() {
            return rol;
        }
    }

    // Inner class para responder un usuario SIN la contraseña encriptada
    public static class UsuarioResponse {
        private Integer id;
        private String nombres;
        private String apellidos;
        private String email;
        private String rol;
        private Boolean activo;

        public UsuarioResponse(Usuario usuario) {
            this.id = usuario.getId();
            this.nombres = usuario.getNombres();
            this.apellidos = usuario.getApellidos();
            this.email = usuario.getEmail();
            this.rol = usuario.getRol();
            this.activo = usuario.getActivo();
        }

        public Integer getId() {
            return id;
        }

        public String getNombres() {
            return nombres;
        }

        public String getApellidos() {
            return apellidos;
        }

        public String getEmail() {
            return email;
        }

        public String getRol() {
            return rol;
        }

        public Boolean getActivo() {
            return activo;
        }
    }
}
