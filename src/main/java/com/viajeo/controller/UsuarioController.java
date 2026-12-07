package com.viajeo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.viajeo.SesionActual;
import com.viajeo.SoloAdmin;
import com.viajeo.controller.UsuarioDto.CambioContrasenaRequest;
import com.viajeo.controller.UsuarioDto.CambioRolRequest;
import com.viajeo.controller.UsuarioDto.UsuarioResponse;
import com.viajeo.service.UsuarioService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "2. Usuarios", description = "Activación y roles (solo administrador)")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final SesionActual sesion;

    public UsuarioController(UsuarioService usuarioService, SesionActual sesion) {
        this.usuarioService = usuarioService;
        this.sesion = sesion;
    }

    @GetMapping
    @SoloAdmin
    @Operation(summary = "Listar usuarios (ADMIN)", description = "activo=false muestra los pendientes de activación.")
    public List<UsuarioResponse> listar(@RequestParam(required = false) Boolean activo) {
        return usuarioService.listar(activo);
    }

    @GetMapping("/me")
    @Operation(summary = "Mis datos")
    public UsuarioResponse yo() {
        return usuarioService.obtener(sesion.usuarioId());
    }

    @PatchMapping("/{id}/activar")
    @SoloAdmin
    @Operation(summary = "Activar un usuario (ADMIN)", description = "Es el paso que permite el login después del registro.")
    public UsuarioResponse activar(@PathVariable Long id) {
        return usuarioService.activar(id);
    }

    @PatchMapping("/{id}/desactivar")
    @SoloAdmin
    @Operation(summary = "Desactivar un usuario (ADMIN)",
            description = "No permite desactivarse a sí mismo ni al último administrador activo.")
    public UsuarioResponse desactivar(@PathVariable Long id) {
        return usuarioService.desactivar(id, sesion.usuarioId());
    }

    @PatchMapping("/{id}/rol")
    @SoloAdmin
    @Operation(summary = "Cambiar el rol de un usuario (ADMIN)")
    public UsuarioResponse cambiarRol(@PathVariable Long id, @Valid @RequestBody CambioRolRequest req) {
        return usuarioService.cambiarRol(id, req.rol());
    }

    @PatchMapping("/me/contrasena")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cambiar mi contraseña")
    public void cambiarContrasena(@Valid @RequestBody CambioContrasenaRequest req) {
        usuarioService.cambiarContrasena(sesion.usuarioId(), req);
    }
}
