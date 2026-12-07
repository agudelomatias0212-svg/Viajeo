package com.viajeo.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.Servicio;
import com.viajeo.models.Viaje;
import com.viajeo.repository.ServicioRepository;
import com.viajeo.repository.ViajeRepository;

// Servicios de un viaje: vuelo, hotel, traslado, seguro u otro.
// Cada vez que cambia un servicio se actualizan las tareas automáticas del viaje.
@Service
public class ServicioService {
    private static final List<String> TIPOS_SERVICIO = List.of("VUELO", "HOTEL", "TRASLADO", "SEGURO", "OTRO");

    private final ServicioRepository servicioRepository;
    private final ViajeRepository viajeRepository;
    private final TareaService tareaService;

    @Autowired
    public ServicioService(ServicioRepository servicioRepository, ViajeRepository viajeRepository,
            TareaService tareaService) {
        this.servicioRepository = servicioRepository;
        this.viajeRepository = viajeRepository;
        this.tareaService = tareaService;
    }

    // El servicio llega con el idViaje al que pertenece.
    public Servicio create(Servicio servicio) {
        Viaje viaje = viajeEditable(servicio.getIdViaje());
        validar(servicio);
        servicio.setId(null);
        Servicio guardado = servicioRepository.create(servicio);
        tareaService.sincronizar(viaje);
        return guardado;
    }

    public List<Servicio> getAll() {
        return servicioRepository.findAll();
    }

    public List<Servicio> getByViaje(Integer idViaje) {
        return servicioRepository.findByIdViaje(idViaje);
    }

    public Optional<Servicio> getById(Integer id) {
        return servicioRepository.findById(id);
    }

    public Optional<Servicio> update(Integer id, Servicio servicio) {
        Optional<Servicio> optionalActual = servicioRepository.findById(id);
        if (optionalActual.isEmpty()) {
            return Optional.empty();
        }
        Servicio actual = optionalActual.get();
        Viaje viaje = viajeEditable(actual.getIdViaje());
        // El viaje y el tipo del servicio no se cambian.
        servicio.setId(id);
        servicio.setIdViaje(actual.getIdViaje());
        servicio.setTipo(actual.getTipo());
        validar(servicio);
        Servicio guardado = servicioRepository.update(servicio);
        tareaService.sincronizar(viaje);
        return Optional.of(guardado);
    }

    public boolean delete(Integer id) {
        Optional<Servicio> optionalActual = servicioRepository.findById(id);
        if (optionalActual.isEmpty()) {
            return false;
        }
        Servicio actual = optionalActual.get();
        Viaje viaje = viajeEditable(actual.getIdViaje());
        // Un viaje confirmado no puede quedar sin servicios, ni un paquete sin seguro.
        if (viaje.getEstado().equals("CONFIRMADO")) {
            int servicios = 0;
            int seguros = 0;
            for (Servicio otro : servicioRepository.findByIdViaje(viaje.getId())) {
                servicios = servicios + 1;
                if (otro.getTipo().equals("SEGURO")) {
                    seguros = seguros + 1;
                }
            }
            if (servicios == 1) {
                throw new IllegalArgumentException("Un viaje confirmado no puede quedar sin servicios");
            }
            if (actual.getTipo().equals("SEGURO") && seguros == 1 && viaje.getTipoVenta().equals("PAQUETE")) {
                throw new IllegalArgumentException("Un paquete confirmado debe conservar el seguro");
            }
        }
        servicioRepository.delete(id);
        tareaService.sincronizar(viaje);
        return true;
    }

    // Busca el viaje y revisa que exista y que no esté cancelado.
    private Viaje viajeEditable(Integer idViaje) {
        if (idViaje == null) {
            throw new IllegalArgumentException("Falta el campo idViaje");
        }
        Optional<Viaje> viaje = viajeRepository.findById(idViaje);
        if (viaje.isEmpty()) {
            throw new IllegalArgumentException("No existe el viaje " + idViaje);
        }
        if (viaje.get().getEstado().equals("CANCELADO")) {
            throw new IllegalArgumentException("El viaje está cancelado y no se puede modificar");
        }
        return viaje.get();
    }

    private void validar(Servicio servicio) {
        if (servicio.getTipo() == null || !TIPOS_SERVICIO.contains(servicio.getTipo())) {
            throw new IllegalArgumentException("tipo debe ser uno de " + TIPOS_SERVICIO);
        }
        if (servicio.getDescripcion() == null || servicio.getDescripcion().isBlank()) {
            throw new IllegalArgumentException("Falta el campo descripcion");
        }
        if (servicio.getPrecioCliente() == null || servicio.getPrecioCliente() < 0) {
            throw new IllegalArgumentException("precioCliente es obligatorio y no puede ser negativo");
        }
        if (servicio.getCosto() == null || servicio.getCosto() < 0) {
            throw new IllegalArgumentException("costo es obligatorio y no puede ser negativo");
        }
        // Estos tres tipos generan una tarea automática, y la tarea se calcula con la fecha.
        boolean generaTarea = servicio.getTipo().equals("VUELO") || servicio.getTipo().equals("HOTEL")
                || servicio.getTipo().equals("TRASLADO");
        if (generaTarea && servicio.getFechaInicio() == null) {
            throw new IllegalArgumentException("Un vuelo, un hotel o un traslado necesita fechaInicio");
        }
        if (servicio.getFechaInicio() != null && servicio.getFechaFin() != null
                && servicio.getFechaFin().isBefore(servicio.getFechaInicio())) {
            throw new IllegalArgumentException("fechaFin no puede ser anterior a fechaInicio");
        }
    }
}
