package com.viajeo.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.AutorizacionDatos;
import com.viajeo.repository.AutorizacionDatosRepository;
import com.viajeo.repository.ClienteRepository;
import com.viajeo.repository.UsuarioRepository;

// Autorización de tratamiento de datos personales (Ley 1581):
// qué cliente la dio, qué usuario la registró, cuándo y por qué canal.
@Service
public class AutorizacionDatosService {
    private static final List<String> CANALES = List.of("WHATSAPP", "PRESENCIAL", "CORREO", "TELEFONO");

    private final AutorizacionDatosRepository autorizacionRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;

    @Autowired
    public AutorizacionDatosService(AutorizacionDatosRepository autorizacionRepository,
            ClienteRepository clienteRepository, UsuarioRepository usuarioRepository) {
        this.autorizacionRepository = autorizacionRepository;
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public AutorizacionDatos create(AutorizacionDatos autorizacion) {
        Utilidades.requerido(autorizacion.getIdCliente(), "idCliente");
        if (clienteRepository.findById(autorizacion.getIdCliente()).isEmpty()) {
            throw new IllegalArgumentException("No existe el cliente " + autorizacion.getIdCliente());
        }
        Utilidades.requerido(autorizacion.getIdUsuario(), "idUsuario");
        if (usuarioRepository.findById(autorizacion.getIdUsuario()).isEmpty()) {
            throw new IllegalArgumentException("No existe el usuario " + autorizacion.getIdUsuario());
        }
        Utilidades.opcion(autorizacion.getCanal(), "canal", CANALES);
        if (Utilidades.vacio(autorizacion.getVersionPolitica())) {
            autorizacion.setVersionPolitica("1.0");
        }
        autorizacion.setId(null);
        autorizacion.setFechaHora(Utilidades.ahora());
        return autorizacionRepository.create(autorizacion);
    }

    public List<AutorizacionDatos> getAll() {
        return autorizacionRepository.findAll();
    }

    public List<AutorizacionDatos> getByCliente(Integer idCliente) {
        return autorizacionRepository.findByIdCliente(idCliente);
    }

    public Optional<AutorizacionDatos> getById(Integer id) {
        return autorizacionRepository.findById(id);
    }
}
