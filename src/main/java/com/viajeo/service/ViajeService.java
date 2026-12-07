package com.viajeo.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.Servicio;
import com.viajeo.models.Tarea;
import com.viajeo.models.Viaje;
import com.viajeo.repository.ClienteRepository;
import com.viajeo.repository.ServicioRepository;
import com.viajeo.repository.UsuarioRepository;
import com.viajeo.repository.ViajeRepository;

// Funcionalidad 1: gestión de viajes.
@Service
public class ViajeService {
    private static final List<String> TIPOS_VENTA = List.of("PAQUETE", "SOLO_TIQUETE", "SOLO_HOTEL", "OTRO");

    private final ViajeRepository viajeRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final ServicioRepository servicioRepository;
    private final TareaService tareaService;

    @Autowired
    public ViajeService(ViajeRepository viajeRepository, ClienteRepository clienteRepository,
            UsuarioRepository usuarioRepository, ServicioRepository servicioRepository, TareaService tareaService) {
        this.viajeRepository = viajeRepository;
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.servicioRepository = servicioRepository;
        this.tareaService = tareaService;
    }

    // Todo viaje nace como COTIZADO.
    public Viaje create(Viaje viaje) {
        validar(viaje);
        if (viaje.getIdCliente() == null || clienteRepository.findById(viaje.getIdCliente()).isEmpty()) {
            throw new IllegalArgumentException("idCliente debe ser el id de un cliente que exista");
        }
        if (viaje.getIdAsesor() == null || usuarioRepository.findById(viaje.getIdAsesor()).isEmpty()) {
            throw new IllegalArgumentException("idAsesor debe ser el id de un usuario que exista");
        }
        viaje.setId(null);
        viaje.setEstado("COTIZADO");
        viaje.setFechaCreacion(LocalDateTime.now());
        return viajeRepository.create(viaje);
    }

    public List<Viaje> getAll() {
        return viajeRepository.findAll();
    }

    public Optional<Viaje> getById(Integer id) {
        return viajeRepository.findById(id);
    }

    // Se pueden cambiar el destino, el tipo de venta y las observaciones.
    public Optional<Viaje> update(Integer id, Viaje viaje) {
        Optional<Viaje> optionalActual = viajeRepository.findById(id);
        if (optionalActual.isEmpty()) {
            return Optional.empty();
        }
        Viaje actual = optionalActual.get();
        if (actual.getEstado().equals("CANCELADO")) {
            throw new IllegalArgumentException("El viaje está cancelado y no se puede modificar");
        }
        // Lo que no se cambia por aquí se copia del viaje guardado.
        viaje.setId(id);
        viaje.setIdCliente(actual.getIdCliente());
        viaje.setIdAsesor(actual.getIdAsesor());
        viaje.setEstado(actual.getEstado());
        viaje.setFechaCreacion(actual.getFechaCreacion());
        validar(viaje);
        // Un viaje confirmado no puede quedar incompleto por una modificación.
        if (viaje.getEstado().equals("CONFIRMADO")) {
            List<String> faltantes = faltantes(viaje);
            if (!faltantes.isEmpty()) {
                throw new IllegalArgumentException("El viaje está confirmado y quedaría incompleto: " + String.join("; ", faltantes));
            }
        }
        Viaje guardado = viajeRepository.update(viaje);
        tareaService.sincronizar(guardado);
        return Optional.of(guardado);
    }

    // Confirmar: revisa que no falte nada, cambia el estado y genera las tareas automáticas.
    public List<Tarea> confirmar(Integer id) {
        Viaje viaje = buscar(id);
        if (!viaje.getEstado().equals("COTIZADO")) {
            throw new IllegalArgumentException("Solo se confirma un viaje cotizado; este está " + viaje.getEstado());
        }
        List<String> faltantes = faltantes(viaje);
        if (!faltantes.isEmpty()) {
            throw new IllegalArgumentException("No se puede confirmar: " + String.join("; ", faltantes));
        }
        viaje.setEstado("CONFIRMADO");
        viaje = viajeRepository.update(viaje);
        return tareaService.sincronizar(viaje);
    }

    // Cancelar: el viaje no se borra; queda CANCELADO y sus tareas pendientes se cancelan.
    public Viaje cancelar(Integer id) {
        Viaje viaje = buscar(id);
        if (viaje.getEstado().equals("CANCELADO")) {
            throw new IllegalArgumentException("El viaje ya está cancelado");
        }
        viaje.setEstado("CANCELADO");
        viaje = viajeRepository.update(viaje);
        tareaService.sincronizar(viaje);
        return viaje;
    }

    // Total y ganancia no se guardan en la base de datos: se calculan sumando los servicios.
    public Map<String, Object> resumen(Integer id) {
        Viaje viaje = buscar(id);
        double total = 0;
        double costo = 0;
        int servicios = 0;
        for (Servicio servicio : servicioRepository.findByIdViaje(id)) {
            total = total + servicio.getPrecioCliente();
            costo = costo + servicio.getCosto();
            servicios = servicios + 1;
        }
        Map<String, Object> resumen = new LinkedHashMap<>();
        resumen.put("idViaje", viaje.getId());
        resumen.put("destino", viaje.getDestino());
        resumen.put("estado", viaje.getEstado());
        resumen.put("servicios", servicios);
        resumen.put("total", total);
        resumen.put("costo", costo);
        resumen.put("ganancia", total - costo);
        return resumen;
    }

    // Lista de lo que le falta al viaje para estar confirmado. Vacía = está completo.
    private List<String> faltantes(Viaje viaje) {
        List<String> faltantes = new ArrayList<>();
        List<Servicio> servicios = servicioRepository.findByIdViaje(viaje.getId());
        if (servicios.isEmpty()) {
            faltantes.add("El viaje no tiene servicios");
        }
        boolean tieneSeguro = false;
        for (Servicio servicio : servicios) {
            if (servicio.getTipo().equals("SEGURO")) {
                tieneSeguro = true;
            }
        }
        if (viaje.getTipoVenta().equals("PAQUETE") && !tieneSeguro) {
            faltantes.add("Un paquete debe incluir un servicio de seguro");
        }
        return faltantes;
    }

    private Viaje buscar(Integer id) {
        Optional<Viaje> viaje = viajeRepository.findById(id);
        if (viaje.isEmpty()) {
            throw new IllegalArgumentException("No existe el viaje " + id);
        }
        return viaje.get();
    }

    private void validar(Viaje viaje) {
        if (viaje.getTipoVenta() == null || !TIPOS_VENTA.contains(viaje.getTipoVenta())) {
            throw new IllegalArgumentException("tipoVenta debe ser uno de " + TIPOS_VENTA);
        }
        if (viaje.getDestino() == null || viaje.getDestino().isBlank()) {
            throw new IllegalArgumentException("Falta el campo destino");
        }
    }
}
