package com.viajeo.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.viajeo.dto.UsuarioDto.CambioContrasenaRequest;
import com.viajeo.dto.UsuarioDto.UsuarioResponse;
import com.viajeo.exception.ApiException;
import com.viajeo.models.Usuario;
import com.viajeo.models.enums.Rol;
import com.viajeo.repository.UsuarioRepository;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepo;
    private final ContrasenaService contrasenaService;

    public UsuarioService(UsuarioRepository usuarioRepo, ContrasenaService contrasenaService) {
        this.usuarioRepo = usuarioRepo;
        this.contrasenaService = contrasenaService;
    }

    /** Uso interno de otros services. */
    public Usuario buscar(Long id) {
        return usuarioRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("No existe el usuario " + id));
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar(Boolean activo) {
        List<Usuario> usuarios = activo == null
                ? usuarioRepo.findAllByOrderByNombresAscApellidosAsc()
                : usuarioRepo.findByActivoOrderByNombresAscApellidosAsc(activo);
        return usuarios.stream().map(UsuarioResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtener(Long id) {
        return UsuarioResponse.de(buscar(id));
    }

    @Transactional
    public UsuarioResponse activar(Long id) {
        Usuario usuario = buscar(id);
        usuario.setActivo(true);
        return UsuarioResponse.de(usuario);
    }

    @Transactional
    public UsuarioResponse desactivar(Long id, Long quienLoHace) {
        Usuario usuario = buscar(id);
        if (usuario.getId().equals(quienLoHace)) {
            throw ApiException.regla("AUTO_DESACTIVACION", "No puedes desactivar tu propia cuenta");
        }
        protegerUltimoAdministrador(usuario);
        usuario.setActivo(false);
        return UsuarioResponse.de(usuario);
    }

    @Transactional
    public UsuarioResponse cambiarRol(Long id, Rol nuevoRol) {
        Usuario usuario = buscar(id);
        if (nuevoRol != Rol.ADMINISTRADOR) {
            protegerUltimoAdministrador(usuario);
        }
        usuario.setRol(nuevoRol);
        return UsuarioResponse.de(usuario);
    }

    /** Única forma de cambiar la contraseña: nunca se vuelve a cifrar al editar otros datos. */
    @Transactional
    public void cambiarContrasena(Long usuarioId, CambioContrasenaRequest req) {
        Usuario usuario = buscar(usuarioId);
        if (!contrasenaService.coincide(req.contrasenaActual(), usuario.getContrasena())) {
            throw ApiException.regla("CONTRASENA_INCORRECTA", "La contraseña actual no es correcta");
        }
        usuario.setContrasena(contrasenaService.cifrar(req.contrasenaNueva()));
    }

    /** El sistema nunca puede quedar sin un administrador activo. */
    private void protegerUltimoAdministrador(Usuario usuario) {
        boolean esAdminActivo = usuario.getRol() == Rol.ADMINISTRADOR && usuario.isActivo();
        if (esAdminActivo && usuarioRepo.countByRolAndActivoTrue(Rol.ADMINISTRADOR) <= 1) {
            throw ApiException.regla("ULTIMO_ADMINISTRADOR", "No se puede dejar el sistema sin un administrador activo");
        }
    }
}
