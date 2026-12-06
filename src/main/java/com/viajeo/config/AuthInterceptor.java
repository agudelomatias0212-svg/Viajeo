package com.viajeo.config;

import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import com.viajeo.exception.ApiException;
import com.viajeo.models.Usuario;
import com.viajeo.models.enums.Rol;
import com.viajeo.repository.UsuarioRepository;
import com.viajeo.service.JwtService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Se ejecuta antes de cada endpoint protegido: exige el token, verifica que el usuario
 * siga activo y revisa el rol en los endpoints marcados con @SoloAdmin.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String USUARIO_ID = "viajeo.usuarioId";
    public static final String USUARIO_ROL = "viajeo.usuarioRol";

    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepo;

    public AuthInterceptor(JwtService jwtService, UsuarioRepository usuarioRepo) {
        this.jwtService = jwtService;
        this.usuarioRepo = usuarioRepo;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod()) || !(handler instanceof HandlerMethod metodo)) {
            return true;
        }
        String encabezado = request.getHeader("Authorization");
        if (encabezado == null || !encabezado.startsWith("Bearer ")) {
            throw ApiException.noAutenticado("TOKEN_FALTANTE", "Debes iniciar sesión (falta el token)");
        }
        Long usuarioId = jwtService.validar(encabezado.substring(7).trim());

        // Se consulta el usuario para que desactivarlo o cambiarle el rol aplique de inmediato.
        Usuario usuario = usuarioRepo.findById(usuarioId).orElse(null);
        if (usuario == null || !usuario.isActivo()) {
            throw ApiException.noAutenticado("SESION_INVALIDA", "La sesión ya no es válida");
        }
        boolean soloAdmin = metodo.hasMethodAnnotation(SoloAdmin.class)
                || metodo.getBeanType().isAnnotationPresent(SoloAdmin.class);
        if (soloAdmin && usuario.getRol() != Rol.ADMINISTRADOR) {
            throw ApiException.prohibido("SIN_PERMISO", "Esta acción solo la puede hacer un administrador");
        }
        request.setAttribute(USUARIO_ID, usuario.getId());
        request.setAttribute(USUARIO_ROL, usuario.getRol());
        return true;
    }
}
