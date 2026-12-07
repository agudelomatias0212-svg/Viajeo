package com.viajeo.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.Pasajero;
import com.viajeo.models.Tarea;
import com.viajeo.models.Viaje;
import com.viajeo.models.ViajePasajero;
import com.viajeo.repository.ClienteRepository;
import com.viajeo.repository.PasajeroRepository;
import com.viajeo.repository.UsuarioRepository;
import com.viajeo.repository.ViajePasajeroRepository;
import com.viajeo.repository.ViajeRepository;

// Funcionalidad 1: gestión de viajes.
@Service
public class ViajeService {
    private static final List<String> TIPOS_VENTA = List.of("PAQUETE", "PLAN_TURISTICO", "SOLO_TIQUETE", "SOLO_HOTEL", "OTRO");

    private final ViajeRepository viajeRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasajeroRepository pasajeroRepository;
    private final ViajePasajeroRepository viajePasajeroRepository;
    private final CalculoViajeService calculoViajeService;
    private final ReglasViajeService reglasViajeService;
    private final MotorTareasService motorTareasService;

    @Autowired
    public ViajeService(ViajeRepository viajeRepository, ClienteRepository clienteRepository,
            UsuarioRepository usuarioRepository, PasajeroRepository pasajeroRepository,
            ViajePasajeroRepository viajePasajeroRepository, CalculoViajeService calculoViajeService,
            ReglasViajeService reglasViajeService, MotorTareasService motorTareasService) {
        this.viajeRepository = viajeRepository;
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.pasajeroRepository = pasajeroRepository;
        this.viajePasajeroRepository = viajePasajeroRepository;
        this.calculoViajeService = calculoViajeService;
        this.reglasViajeService = reglasViajeService;
        this.motorTareasService = motorTareasService;
    }

    // Todo viaje nace como COTIZADO.
    public Viaje create(Viaje viaje) {
        validar(viaje);
        if (clienteRepository.findById(viaje.getIdCliente()).isEmpty()) {
            throw new IllegalArgumentException("No existe el cliente " + viaje.getIdCliente());
        }
        if (usuarioRepository.findById(viaje.getIdAsesor()).isEmpty()) {
            throw new IllegalArgumentException("No existe el usuario " + viaje.getIdAsesor());
        }
        viaje.setId(null);
        viaje.setEstado("COTIZADO");
        viaje.setFechaCreacion(Utilidades.ahora());
        viaje.setFechaConfirmacion(null);
        viaje.setFechaCancelacion(null);
        return viajeRepository.create(viaje);
    }

    public List<Viaje> getAll() {
        return viajeRepository.findAll();
    }

    public Optional<Viaje> getById(Integer id) {
        return viajeRepository.findById(id);
    }

    public Optional<Viaje> update(Integer id, Viaje viaje) {
        Optional<Viaje> optionalActual = viajeRepository.findById(id);
        if (optionalActual.isEmpty()) {
            return Optional.empty();
        }
        Viaje actual = optionalActual.get();
        reglasViajeService.exigirNoCancelado(actual);
        // Lo que no se cambia por aquí se copia del viaje guardado.
        viaje.setId(id);
        viaje.setIdCliente(actual.getIdCliente());
        viaje.setIdAsesor(actual.getIdAsesor());
        viaje.setEstado(actual.getEstado());
        viaje.setFechaCreacion(actual.getFechaCreacion());
        viaje.setFechaConfirmacion(actual.getFechaConfirmacion());
        viaje.setFechaCancelacion(actual.getFechaCancelacion());
        validar(viaje);
        if (calculoViajeService.saldo(viaje) < 0) {
            throw new IllegalArgumentException("El total del viaje quedaría por debajo de lo que el cliente ya abonó");
        }
        // Un viaje confirmado no puede quedar incompleto por una modificación.
        if (viaje.getEstado().equals("CONFIRMADO")) {
            List<String> faltantes = reglasViajeService.faltantes(viaje, false);
            if (!faltantes.isEmpty()) {
                throw new IllegalArgumentException("El viaje está confirmado y quedaría incompleto: " + String.join("; ", faltantes));
            }
        }
        Viaje guardado = viajeRepository.update(viaje);
        motorTareasService.sincronizar(guardado, null);
        return Optional.of(guardado);
    }

    // --- Pasajeros del viaje ---

    public List<Pasajero> getPasajeros(Integer idViaje) {
        List<Pasajero> pasajeros = new ArrayList<>();
        for (ViajePasajero viajePasajero : viajePasajeroRepository.findByIdViaje(idViaje)) {
            Optional<Pasajero> pasajero = pasajeroRepository.findById(viajePasajero.getIdPasajero());
            if (pasajero.isPresent()) {
                pasajeros.add(pasajero.get());
            }
        }
        return pasajeros;
    }

    public List<Pasajero> addPasajero(Integer idViaje, Integer idPasajero) {
        Viaje viaje = buscar(idViaje);
        reglasViajeService.exigirNoCancelado(viaje);
        if (pasajeroRepository.findById(idPasajero).isEmpty()) {
            throw new IllegalArgumentException("No existe el pasajero " + idPasajero);
        }
        for (ViajePasajero viajePasajero : viajePasajeroRepository.findByIdViaje(idViaje)) {
            if (viajePasajero.getIdPasajero().equals(idPasajero)) {
                throw new IllegalArgumentException("El pasajero ya está en el viaje");
            }
        }
        ViajePasajero nuevo = new ViajePasajero();
        nuevo.setIdViaje(idViaje);
        nuevo.setIdPasajero(idPasajero);
        viajePasajeroRepository.create(nuevo);
        return getPasajeros(idViaje);
    }

    public List<Pasajero> removePasajero(Integer idViaje, Integer idPasajero) {
        Viaje viaje = buscar(idViaje);
        reglasViajeService.exigirNoCancelado(viaje);
        List<ViajePasajero> actuales = viajePasajeroRepository.findByIdViaje(idViaje);
        if (viaje.getEstado().equals("CONFIRMADO") && actuales.size() == 1) {
            throw new IllegalArgumentException("Un viaje confirmado no puede quedar sin pasajeros");
        }
        for (ViajePasajero viajePasajero : actuales) {
            if (viajePasajero.getIdPasajero().equals(idPasajero)) {
                viajePasajeroRepository.delete(viajePasajero.getId());
            }
        }
        return getPasajeros(idViaje);
    }

    // --- Cambios de estado ---

    // Confirmar: revisa que no falte nada, cambia el estado y genera las tareas automáticas.
    public List<Tarea> confirmar(Integer idViaje) {
        Viaje viaje = buscar(idViaje);
        if (!viaje.getEstado().equals("COTIZADO")) {
            throw new IllegalArgumentException("Solo se confirma un viaje cotizado; este está " + viaje.getEstado());
        }
        List<String> faltantes = reglasViajeService.faltantes(viaje, true);
        if (!faltantes.isEmpty()) {
            throw new IllegalArgumentException("No se puede confirmar: " + String.join("; ", faltantes));
        }
        viaje.setEstado("CONFIRMADO");
        viaje.setFechaConfirmacion(Utilidades.ahora());
        viaje = viajeRepository.update(viaje);
        return motorTareasService.sincronizar(viaje, viaje.getIdAsesor());
    }

    // Cancelar: el viaje no se borra; queda CANCELADO y sus tareas automáticas pendientes se cancelan.
    public Viaje cancelar(Integer idViaje) {
        Viaje viaje = buscar(idViaje);
        reglasViajeService.exigirNoCancelado(viaje);
        viaje.setEstado("CANCELADO");
        viaje.setFechaCancelacion(Utilidades.ahora());
        viaje = viajeRepository.update(viaje);
        motorTareasService.sincronizar(viaje, null);
        return viaje;
    }

    public Map<String, Object> resumen(Integer idViaje) {
        return calculoViajeService.resumen(buscar(idViaje));
    }

    private Viaje buscar(Integer idViaje) {
        Optional<Viaje> viaje = viajeRepository.findById(idViaje);
        if (viaje.isEmpty()) {
            throw new IllegalArgumentException("No existe el viaje " + idViaje);
        }
        return viaje.get();
    }

    private void validar(Viaje viaje) {
        Utilidades.requerido(viaje.getIdCliente(), "idCliente");
        Utilidades.requerido(viaje.getIdAsesor(), "idAsesor");
        Utilidades.opcion(viaje.getTipoVenta(), "tipoVenta", TIPOS_VENTA);
        Utilidades.requerido(viaje.getDestino(), "destino");
        Utilidades.noNegativo(viaje.getCargoAsesoria(), "cargoAsesoria");
    }
}
