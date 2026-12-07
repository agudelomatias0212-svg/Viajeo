package com.viajeo.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.Cliente;
import com.viajeo.models.Servicio;
import com.viajeo.models.Tarea;
import com.viajeo.models.Viaje;
import com.viajeo.repository.ClienteRepository;
import com.viajeo.repository.ServicioRepository;
import com.viajeo.repository.TareaRepository;
import com.viajeo.repository.UsuarioRepository;

// Funcionalidad 2: tareas automáticas.
// Las tareas no se escriben a mano: se crean solas a partir de los servicios de un viaje confirmado.
@Service
public class TareaService {
    private static final List<String> ESTADOS = List.of("PENDIENTE", "COMPLETADA", "CANCELADA");

    private final TareaRepository tareaRepository;
    private final ServicioRepository servicioRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;

    @Autowired
    public TareaService(TareaRepository tareaRepository, ServicioRepository servicioRepository,
            ClienteRepository clienteRepository, UsuarioRepository usuarioRepository) {
        this.tareaRepository = tareaRepository;
        this.servicioRepository = servicioRepository;
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public List<Tarea> getAll() {
        return tareaRepository.findAll();
    }

    public List<Tarea> getByViaje(Integer idViaje) {
        return tareaRepository.findByIdViaje(idViaje);
    }

    public List<Tarea> getByEstado(String estado) {
        if (!ESTADOS.contains(estado)) {
            throw new IllegalArgumentException("El estado debe ser uno de " + ESTADOS);
        }
        return tareaRepository.findByEstado(estado);
    }

    public Optional<Tarea> getById(Integer id) {
        return tareaRepository.findById(id);
    }

    // Completar: se guarda quién la hizo (completadaPor) y cuándo.
    public Optional<Tarea> completar(Integer id, Tarea datos) {
        Optional<Tarea> optionalTarea = tareaRepository.findById(id);
        if (optionalTarea.isEmpty()) {
            return Optional.empty();
        }
        Tarea tarea = optionalTarea.get();
        if (!tarea.getEstado().equals("PENDIENTE")) {
            throw new IllegalArgumentException("Solo se completa una tarea pendiente; esta está " + tarea.getEstado());
        }
        if (datos.getCompletadaPor() == null || usuarioRepository.findById(datos.getCompletadaPor()).isEmpty()) {
            throw new IllegalArgumentException("completadaPor debe ser el id de un usuario que exista");
        }
        tarea.setEstado("COMPLETADA");
        tarea.setCompletadaPor(datos.getCompletadaPor());
        tarea.setCompletadaEn(LocalDateTime.now());
        return Optional.of(tareaRepository.update(tarea));
    }

    // Deja las tareas de un viaje como deben estar. Se llama cada vez que cambia el viaje o
    // uno de sus servicios, y se puede ejecutar muchas veces sin duplicar tareas, porque
    // cada servicio tiene máximo una tarea. Devuelve las tareas que se crearon.
    public List<Tarea> sincronizar(Viaje viaje) {
        List<Tarea> creadas = new ArrayList<>();
        List<Tarea> tareasDelViaje = tareaRepository.findByIdViaje(viaje.getId());

        // Paso 1: si el viaje se canceló, se cancelan sus tareas pendientes.
        if (viaje.getEstado().equals("CANCELADO")) {
            for (Tarea tarea : tareasDelViaje) {
                if (tarea.getEstado().equals("PENDIENTE")) {
                    tarea.setEstado("CANCELADA");
                    tareaRepository.update(tarea);
                }
            }
            return creadas;
        }

        // Paso 2: un viaje cotizado todavía no genera tareas.
        if (viaje.getEstado().equals("COTIZADO")) {
            return creadas;
        }

        String cliente = "";
        Optional<Cliente> optionalCliente = clienteRepository.findById(viaje.getIdCliente());
        if (optionalCliente.isPresent()) {
            cliente = optionalCliente.get().getNombres() + " " + optionalCliente.get().getApellidos();
        }

        // Paso 3: por cada servicio se crea su tarea si falta, o se actualiza si sigue pendiente.
        List<Integer> serviciosDelViaje = new ArrayList<>();
        for (Servicio servicio : servicioRepository.findByIdViaje(viaje.getId())) {
            serviciosDelViaje.add(servicio.getId());
            String tipo = tipoDeTarea(servicio);
            if (tipo == null) {
                continue; // este tipo de servicio no genera tarea (por ejemplo, el seguro)
            }
            String titulo = nombreDeTarea(tipo) + ": " + servicio.getDescripcion() + " — " + cliente;
            LocalDateTime vence = vencimiento(servicio);

            Tarea existente = null;
            for (Tarea tarea : tareasDelViaje) {
                if (tarea.getIdServicio().equals(servicio.getId())) {
                    existente = tarea;
                }
            }
            if (existente == null) {
                Tarea nueva = new Tarea();
                nueva.setIdViaje(viaje.getId());
                nueva.setIdServicio(servicio.getId());
                nueva.setIdResponsable(viaje.getIdAsesor());
                nueva.setTipo(tipo);
                nueva.setTitulo(titulo);
                nueva.setVenceEn(vence);
                nueva.setEstado("PENDIENTE");
                nueva.setFechaCreacion(LocalDateTime.now());
                creadas.add(tareaRepository.create(nueva));
            } else if (existente.getEstado().equals("PENDIENTE")) {
                // Si cambió la fecha o la descripción del servicio, la tarea se actualiza.
                existente.setTitulo(titulo);
                existente.setVenceEn(vence);
                tareaRepository.update(existente);
            }
            // Una tarea COMPLETADA no se toca.
        }

        // Paso 4: si se eliminó un servicio, su tarea pendiente se cancela.
        for (Tarea tarea : tareasDelViaje) {
            if (tarea.getEstado().equals("PENDIENTE") && !serviciosDelViaje.contains(tarea.getIdServicio())) {
                tarea.setEstado("CANCELADA");
                tareaRepository.update(tarea);
            }
        }
        return creadas;
    }

    // Qué tarea genera cada tipo de servicio (null = ninguna).
    private String tipoDeTarea(Servicio servicio) {
        if (servicio.getTipo().equals("VUELO")) {
            return "CHECKIN";
        }
        if (servicio.getTipo().equals("HOTEL")) {
            return "CONFIRMAR_HOTEL";
        }
        if (servicio.getTipo().equals("TRASLADO")) {
            return "CONFIRMAR_TRASLADO";
        }
        return null;
    }

    private String nombreDeTarea(String tipo) {
        if (tipo.equals("CHECKIN")) {
            return "Hacer check-in";
        }
        if (tipo.equals("CONFIRMAR_HOTEL")) {
            return "Confirmar hotel";
        }
        return "Confirmar traslado";
    }

    // Cuándo vence la tarea: check-in 48 horas antes del vuelo, hotel 3 días antes del ingreso
    // y traslado 2 días antes.
    private LocalDateTime vencimiento(Servicio servicio) {
        if (servicio.getTipo().equals("VUELO")) {
            return servicio.getFechaInicio().minusHours(48);
        }
        if (servicio.getTipo().equals("HOTEL")) {
            return servicio.getFechaInicio().minusDays(3);
        }
        return servicio.getFechaInicio().minusDays(2);
    }
}
