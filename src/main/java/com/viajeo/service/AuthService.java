package com.viajeo.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.viajeo.dto.AuthDto.LoginRequest;
import com.viajeo.dto.AuthDto.LoginResponse;
import com.viajeo.dto.AuthDto.RegistroRequest;
import com.viajeo.dto.UsuarioDto.UsuarioResponse;
import com.viajeo.exception.ApiException;
import com.viajeo.models.Usuario;
import com.viajeo.models.enums.Rol;
import com.viajeo.repository.UsuarioRepository;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepo;
    private final ContrasenaService contrasenaService;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarioRepo, ContrasenaService contrasenaService, JwtService jwtService) {
        this.usuarioRepo = usuarioRepo;
        this.contrasenaService = contrasenaService;
        this.jwtService = jwtService;
    }

    /** Crea un ASESOR inactivo: no puede entrar hasta que un administrador lo active. */
    @Transactional
    public UsuarioResponse registrar(RegistroRequest req) {
        String email = req.email().trim().toLowerCase();
        if (usuarioRepo.existsByEmail(email)) {
            throw ApiException.conflicto("EMAIL_DUPLICADO", "Ya existe un usuario con ese email");
        }
        Usuario usuario = new Usuario();
        usuario.setNombres(req.nombres().trim());
        usuario.setApellidos(req.apellidos().trim());
        usuario.setEmail(email);
        usuario.setContrasena(contrasenaService.cifrar(req.contrasena()));
        usuario.setRol(Rol.ASESOR);
        usuario.setActivo(false);
        return UsuarioResponse.de(usuarioRepo.save(usuario));
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest req) {
        // Busca solo ese usuario (no carga todos) y responde igual si no existe o si la clave es incorrecta.
        Usuario usuario = usuarioRepo.findByEmail(req.email().trim().toLowerCase()).orElse(null);
        if (usuario == null || !contrasenaService.coincide(req.contrasena(), usuario.getContrasena())) {
            throw ApiException.noAutenticado("CREDENCIALES_INVALIDAS", "Credenciales inválidas");
        }
        if (!usuario.isActivo()) {
            throw ApiException.prohibido("CUENTA_PENDIENTE", "Cuenta pendiente de activación por un administrador");
        }
        JwtService.Token token = jwtService.crear(usuario);
        return new LoginResponse(token.valor(), token.vence(), usuario.getId(),
                usuario.getNombres() + " " + usuario.getApellidos(), usuario.getRol());
    }
}
