package com.viajeo.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.viajeo.controller.AuthDto.LoginRequest;
import com.viajeo.controller.AuthDto.LoginResponse;
import com.viajeo.controller.AuthDto.RegistroRequest;
import com.viajeo.controller.UsuarioDto.UsuarioResponse;
import com.viajeo.service.AuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "1. Autenticación", description = "Registro y login (públicos)")
@SecurityRequirements // estos endpoints no piden token
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar un usuario",
            description = "Crea un ASESOR inactivo. Un administrador debe activarlo antes de que pueda iniciar sesión.")
    public UsuarioResponse registrar(@Valid @RequestBody RegistroRequest req) {
        return authService.registrar(req);
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión",
            description = "Devuelve el token JWT (8 horas). 401 si las credenciales son inválidas; 403 si la cuenta está pendiente.")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }
}
