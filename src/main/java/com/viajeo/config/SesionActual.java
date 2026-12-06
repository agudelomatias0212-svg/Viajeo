package com.viajeo.config;

import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import com.viajeo.exception.ApiException;
import com.viajeo.models.enums.Rol;

/** Da a los controllers el usuario del token que AuthInterceptor ya validó. */
@Component
public class SesionActual {

    public Long usuarioId() {
        return (Long) atributo(AuthInterceptor.USUARIO_ID);
    }

    public Rol rol() {
        return (Rol) atributo(AuthInterceptor.USUARIO_ROL);
    }

    private Object atributo(String nombre) {
        RequestAttributes peticion = RequestContextHolder.getRequestAttributes();
        Object valor = peticion == null ? null : peticion.getAttribute(nombre, RequestAttributes.SCOPE_REQUEST);
        if (valor == null) {
            throw ApiException.noAutenticado("TOKEN_FALTANTE", "Debes iniciar sesión (falta el token)");
        }
        return valor;
    }
}
