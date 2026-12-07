package com.viajeo.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.Cliente;
import com.viajeo.repository.ClienteRepository;
import com.viajeo.repository.ViajeRepository;

@Service
public class ClienteService {
    private final ClienteRepository clienteRepository;
    private final ViajeRepository viajeRepository;

    @Autowired
    public ClienteService(ClienteRepository clienteRepository, ViajeRepository viajeRepository) {
        this.clienteRepository = clienteRepository;
        this.viajeRepository = viajeRepository;
    }

    public Cliente create(Cliente cliente) {
        validar(cliente);
        if (clienteRepository.findByTelefono(cliente.getTelefono()).isPresent()) {
            throw new IllegalArgumentException("Ya existe un cliente con ese teléfono");
        }
        cliente.setId(null);
        cliente.setFechaCreacion(LocalDateTime.now());
        return clienteRepository.create(cliente);
    }

    public List<Cliente> getAll() {
        return clienteRepository.findAll();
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

    // Un cliente con viajes no se puede eliminar.
    public boolean delete(Integer id) {
        if (!viajeRepository.findByIdCliente(id).isEmpty()) {
            throw new IllegalArgumentException("El cliente tiene viajes y no se puede eliminar");
        }
        return clienteRepository.delete(id);
    }

    private void validar(Cliente cliente) {
        if (cliente.getNombres() == null || cliente.getNombres().isBlank()) {
            throw new IllegalArgumentException("Falta el campo nombres");
        }
        if (cliente.getApellidos() == null || cliente.getApellidos().isBlank()) {
            throw new IllegalArgumentException("Falta el campo apellidos");
        }
        if (cliente.getTelefono() == null || cliente.getTelefono().isBlank()) {
            throw new IllegalArgumentException("Falta el campo telefono");
        }
        cliente.setTelefono(cliente.getTelefono().replace(" ", ""));
    }
}
