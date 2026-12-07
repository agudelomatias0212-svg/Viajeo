package com.viajeo.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.AutorizacionDatos;
import com.viajeo.models.Cliente;
import com.viajeo.repository.AutorizacionDatosRepository;
import com.viajeo.repository.ClienteRepository;
import com.viajeo.repository.UsuarioRepository;
import com.viajeo.repository.ViajeRepository;

@Service
public class ClienteService {
    private static final List<String> CANALES = List.of("WHATSAPP", "PRESENCIAL", "CORREO", "TELEFONO");

    private final ClienteRepository clienteRepository;
    private final AutorizacionDatosRepository autorizacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final ViajeRepository viajeRepository;

    @Autowired
    public ClienteService(ClienteRepository clienteRepository, AutorizacionDatosRepository autorizacionRepository,
            UsuarioRepository usuarioRepository, ViajeRepository viajeRepository) {
        this.clienteRepository = clienteRepository;
        this.autorizacionRepository = autorizacionRepository;
        this.usuarioRepository = usuarioRepository;
        this.viajeRepository = viajeRepository;
    }

    public Cliente create(Cliente cliente) {
        validar(cliente);
        if (clienteRepository.findByTelefono(cliente.getTelefono()).isPresent()) {
            throw new IllegalArgumentException("Ya existe un cliente con ese teléfono");
        }
        cliente.setId(null);
        cliente.setFechaCreacion(Utilidades.ahora());
        return clienteRepository.create(cliente);
    }

    public List<Cliente> getAll() {
        return clienteRepository.findAll();
    }

    // Busca por nombres, apellidos o teléfono.
    public List<Cliente> buscar(String texto) {
        return clienteRepository.buscar("%" + texto.trim() + "%");
    }

    public Optional<Cliente> getById(Integer id) {
        return clienteRepository.findById(id);
    }

    public Optional<Cliente> update(Integer id, Cliente cliente) {
        Optional<Cliente> optionalActual = clienteRepository.findById(id);
        if (optionalActual.isEmpty()) {
            return Optional.empty();
        }
        validar(cliente);
        Optional<Cliente> conEseTelefono = clienteRepository.findByTelefono(cliente.getTelefono());
        if (conEseTelefono.isPresent() && !conEseTelefono.get().getId().equals(id)) {
            throw new IllegalArgumentException("Ya existe un cliente con ese teléfono");
        }
        cliente.setId(id);
        cliente.setFechaCreacion(optionalActual.get().getFechaCreacion());
        return Optional.of(clienteRepository.update(cliente));
    }

    public boolean delete(Integer id) {
        if (!viajeRepository.findByIdCliente(id).isEmpty()) {
            throw new IllegalArgumentException("El cliente tiene viajes y no se puede eliminar");
        }
        return clienteRepository.delete(id);
    }

    // Autorización de tratamiento de datos personales (Ley 1581): quién la registró, cuándo y por qué canal.
    public AutorizacionDatos createAutorizacion(Integer idCliente, AutorizacionDatos autorizacion) {
        if (clienteRepository.findById(idCliente).isEmpty()) {
            throw new IllegalArgumentException("No existe el cliente " + idCliente);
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
        autorizacion.setIdCliente(idCliente);
        autorizacion.setFechaHora(Utilidades.ahora());
        return autorizacionRepository.create(autorizacion);
    }

    public List<AutorizacionDatos> getAutorizaciones(Integer idCliente) {
        return autorizacionRepository.findByIdCliente(idCliente);
    }

    private void validar(Cliente cliente) {
        Utilidades.requerido(cliente.getNombres(), "nombres");
        Utilidades.requerido(cliente.getApellidos(), "apellidos");
        Utilidades.requerido(cliente.getTelefono(), "telefono");
        cliente.setTelefono(cliente.getTelefono().replace(" ", ""));
    }
}
