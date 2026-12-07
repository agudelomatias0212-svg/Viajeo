package com.viajeo.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.Proveedor;
import com.viajeo.repository.ProveedorRepository;

// Proveedores de la agencia: mayoristas, hoteles, aseguradoras...
@Service
public class ProveedorService {
    private static final List<String> TIPOS_PROVEEDOR = List.of("MAYORISTA", "HOTELES", "AEROLINEA", "ASEGURADORA", "TRANSPORTE", "OTRO");

    private final ProveedorRepository proveedorRepository;

    @Autowired
    public ProveedorService(ProveedorRepository proveedorRepository) {
        this.proveedorRepository = proveedorRepository;
    }

    public Proveedor create(Proveedor proveedor) {
        validar(proveedor);
        proveedor.setId(null);
        return proveedorRepository.create(proveedor);
    }

    public List<Proveedor> getAll() {
        return proveedorRepository.findAll();
    }

    public Optional<Proveedor> getById(Integer id) {
        return proveedorRepository.findById(id);
    }

    public Optional<Proveedor> update(Integer id, Proveedor proveedor) {
        if (proveedorRepository.findById(id).isEmpty()) {
            return Optional.empty();
        }
        validar(proveedor);
        proveedor.setId(id);
        return Optional.of(proveedorRepository.update(proveedor));
    }

    private void validar(Proveedor proveedor) {
        Utilidades.requerido(proveedor.getNombre(), "nombre");
        Utilidades.opcion(proveedor.getTipo(), "tipo", TIPOS_PROVEEDOR);
    }
}
