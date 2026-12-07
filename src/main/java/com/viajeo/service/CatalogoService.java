package com.viajeo.service;

import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.Aerolinea;
import com.viajeo.models.Aeropuerto;
import com.viajeo.models.Proveedor;
import com.viajeo.models.ReglaTarea;
import com.viajeo.repository.AerolineaRepository;
import com.viajeo.repository.AeropuertoRepository;
import com.viajeo.repository.ProveedorRepository;
import com.viajeo.repository.ReglaTareaRepository;

// Listas de apoyo que casi no cambian: aerolíneas, aeropuertos, proveedores y reglas de tareas.
@Service
public class CatalogoService {
    private static final List<String> TIPOS_PROVEEDOR = List.of("MAYORISTA", "HOTELES", "AEROLINEA", "ASEGURADORA", "TRANSPORTE", "OTRO");
    private static final List<String> UNIDADES = List.of("HORAS", "DIAS");

    private final AerolineaRepository aerolineaRepository;
    private final AeropuertoRepository aeropuertoRepository;
    private final ProveedorRepository proveedorRepository;
    private final ReglaTareaRepository reglaTareaRepository;

    @Autowired
    public CatalogoService(AerolineaRepository aerolineaRepository, AeropuertoRepository aeropuertoRepository,
            ProveedorRepository proveedorRepository, ReglaTareaRepository reglaTareaRepository) {
        this.aerolineaRepository = aerolineaRepository;
        this.aeropuertoRepository = aeropuertoRepository;
        this.proveedorRepository = proveedorRepository;
        this.reglaTareaRepository = reglaTareaRepository;
    }

    // --- Aerolíneas ---

    public List<Aerolinea> getAerolineas() {
        return aerolineaRepository.findAll();
    }

    public Aerolinea createAerolinea(Aerolinea aerolinea) {
        validarAerolinea(aerolinea);
        aerolinea.setId(null);
        return aerolineaRepository.create(aerolinea);
    }

    public Optional<Aerolinea> updateAerolinea(Integer id, Aerolinea aerolinea) {
        if (aerolineaRepository.findById(id).isEmpty()) {
            return Optional.empty();
        }
        validarAerolinea(aerolinea);
        aerolinea.setId(id);
        return Optional.of(aerolineaRepository.update(aerolinea));
    }

    // Cada aerolínea abre el check-in con distintas horas de anticipación.
    private void validarAerolinea(Aerolinea aerolinea) {
        Utilidades.requerido(aerolinea.getNombre(), "nombre");
        if (aerolinea.getHorasCheckin() == null || aerolinea.getHorasCheckin() <= 0) {
            throw new IllegalArgumentException("horasCheckin debe ser mayor que cero");
        }
    }

    // --- Aeropuertos ---

    public List<Aeropuerto> getAeropuertos() {
        return aeropuertoRepository.findAll();
    }

    public Aeropuerto createAeropuerto(Aeropuerto aeropuerto) {
        validarAeropuerto(aeropuerto);
        if (aeropuertoRepository.findById(aeropuerto.getCodigoIata()).isPresent()) {
            throw new IllegalArgumentException("Ya existe el aeropuerto " + aeropuerto.getCodigoIata());
        }
        return aeropuertoRepository.create(aeropuerto);
    }

    public Optional<Aeropuerto> updateAeropuerto(String codigoIata, Aeropuerto aeropuerto) {
        if (aeropuertoRepository.findById(codigoIata.toUpperCase()).isEmpty()) {
            return Optional.empty();
        }
        aeropuerto.setCodigoIata(codigoIata);
        validarAeropuerto(aeropuerto);
        return Optional.of(aeropuertoRepository.update(aeropuerto));
    }

    private void validarAeropuerto(Aeropuerto aeropuerto) {
        Utilidades.requerido(aeropuerto.getCodigoIata(), "codigoIata");
        aeropuerto.setCodigoIata(aeropuerto.getCodigoIata().trim().toUpperCase());
        if (aeropuerto.getCodigoIata().length() != 3) {
            throw new IllegalArgumentException("El código IATA del aeropuerto tiene 3 letras");
        }
        Utilidades.requerido(aeropuerto.getNombre(), "nombre");
        Utilidades.requerido(aeropuerto.getCiudad(), "ciudad");
        Utilidades.requerido(aeropuerto.getPais(), "pais");
        Utilidades.requerido(aeropuerto.getZonaHoraria(), "zonaHoraria");
        try {
            ZoneId.of(aeropuerto.getZonaHoraria());
        } catch (Exception e) {
            throw new IllegalArgumentException("La zona horaria no existe (ejemplo válido: America/Bogota)");
        }
    }

    // --- Proveedores ---

    public List<Proveedor> getProveedores() {
        return proveedorRepository.findAll();
    }

    public Proveedor createProveedor(Proveedor proveedor) {
        Utilidades.requerido(proveedor.getNombre(), "nombre");
        Utilidades.opcion(proveedor.getTipo(), "tipo", TIPOS_PROVEEDOR);
        proveedor.setId(null);
        return proveedorRepository.create(proveedor);
    }

    public Optional<Proveedor> updateProveedor(Integer id, Proveedor proveedor) {
        if (proveedorRepository.findById(id).isEmpty()) {
            return Optional.empty();
        }
        Utilidades.requerido(proveedor.getNombre(), "nombre");
        Utilidades.opcion(proveedor.getTipo(), "tipo", TIPOS_PROVEEDOR);
        proveedor.setId(id);
        return Optional.of(proveedorRepository.update(proveedor));
    }

    // --- Reglas de tareas: cuánto antes o después del evento vence cada tarea automática ---

    public List<ReglaTarea> getReglas() {
        return reglaTareaRepository.findAll();
    }

    // Solo se cambia el tiempo y si está activa; el tipo de tarea de la regla no se modifica.
    public Optional<ReglaTarea> updateRegla(Integer id, ReglaTarea regla) {
        Optional<ReglaTarea> optionalActual = reglaTareaRepository.findById(id);
        if (optionalActual.isEmpty()) {
            return Optional.empty();
        }
        Utilidades.requerido(regla.getDesplazamiento(), "desplazamiento");
        Utilidades.opcion(regla.getUnidad(), "unidad", UNIDADES);
        regla.setId(id);
        regla.setTipoTarea(optionalActual.get().getTipoTarea());
        return Optional.of(reglaTareaRepository.update(regla));
    }
}
