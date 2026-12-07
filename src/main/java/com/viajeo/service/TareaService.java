package com.viajeo.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.Tarea;
import com.viajeo.models.Viaje;
import com.viajeo.repository.TareaRepository;
import com.viajeo.repository.UsuarioRepository;
import com.viajeo.repository.ViajeRepository;

// Tareas: las automáticas las crea el MotorTareasService; aquí se consultan, se completan
// y se manejan las tareas manuales que escribe el asesor.
@Service
public class TareaService {
    private static final List<String> ESTADOS = List.of("PENDIENTE", "COMPLETADA", "CANCELADA");
    private static final List<String> MEDIOS_ENTREGA = List.of("FISICO", "DIGITAL", "AMBOS");

    private final TareaRepository tareaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ViajeRepository viajeRepository;
    private final CalculoViajeService calculoViajeService;

    @Autowired
    public TareaService(TareaRepository tareaRepository, UsuarioRepository usuarioRepository,
            ViajeRepository viajeRepository, CalculoViajeService calculoViajeService) {
        this.tareaRepository = tareaRepository;
        this.usuarioRepository = usuarioRepository;
        this.viajeRepository = viajeRepository;
        this.calculoViajeService = calculoViajeService;
    }

    public List<Tarea> getAll() {
        return tareaRepository.findAll();
    }

    public List<Tarea> getByEstado(String estado) {
        Utilidades.opcion(estado, "estado", ESTADOS);
        return tareaRepository.findByEstado(estado);
    }

    public List<Tarea> getByViaje(Integer idViaje) {
        return tareaRepository.findByIdViaje(idViaje);
    }

    public Optional<Tarea> getById(Integer id) {
        return tareaRepository.findById(id);
    }

    // Tarea manual: la escribe el asesor (por ejemplo, "llamar al cliente por la visa").
    public Tarea create(Tarea tarea) {
        validarManual(tarea);
        tarea.setId(null);
        tarea.setOrigen("MANUAL");
        tarea.setEstado("PENDIENTE");
        tarea.setIdRegla(null);
        tarea.setClaveOrigen(null);
        tarea.setCompletadaPor(null);
        tarea.setCompletadaEn(null);
        tarea.setMedioEntrega(null);
        tarea.setFechaCreacion(Utilidades.ahora());
        return tareaRepository.create(tarea);
    }

    // Solo se editan las tareas manuales pendientes; las automáticas las mantiene el motor.
    public Optional<Tarea> update(Integer id, Tarea tarea) {
        Optional<Tarea> optionalActual = tareaRepository.findById(id);
        if (optionalActual.isEmpty()) {
            return Optional.empty();
        }
        Tarea actual = optionalActual.get();
        exigirManualPendiente(actual);
        validarManual(tarea);
        actual.setTitulo(tarea.getTitulo());
        actual.setDescripcion(tarea.getDescripcion());
        actual.setVenceEn(tarea.getVenceEn());
        actual.setIdResponsable(tarea.getIdResponsable());
        return Optional.of(tareaRepository.update(actual));
    }

    // Completar: se guarda quién la hizo y cuándo. La entrega del paquete pide además el medio.
    public Tarea completar(Integer id, Tarea datos) {
        Tarea tarea = buscar(id);
        if (!tarea.getEstado().equals("PENDIENTE")) {
            throw new IllegalArgumentException("Solo se completa una tarea pendiente; esta está " + tarea.getEstado());
        }
        Utilidades.requerido(datos.getCompletadaPor(), "completadaPor");
        if (usuarioRepository.findById(datos.getCompletadaPor()).isEmpty()) {
            throw new IllegalArgumentException("No existe el usuario " + datos.getCompletadaPor());
        }
        boolean esEntrega = tarea.getClaveOrigen() != null && tarea.getClaveOrigen().startsWith("ENTREGAR_PAQUETE");
        if (esEntrega) {
            Utilidades.opcion(datos.getMedioEntrega(), "medioEntrega", MEDIOS_ENTREGA);
            tarea.setMedioEntrega(datos.getMedioEntrega());
        }
        tarea.setEstado("COMPLETADA");
        tarea.setCompletadaPor(datos.getCompletadaPor());
        tarea.setCompletadaEn(Utilidades.ahora());
        return tareaRepository.update(tarea);
    }

    public Tarea cancelar(Integer id) {
        Tarea tarea = buscar(id);
        exigirManualPendiente(tarea);
        tarea.setEstado("CANCELADA");
        return tareaRepository.update(tarea);
    }

    // Tablero del día: qué hay que hacer hoy y a quién hay que cobrarle.
    public Map<String, Object> tablero() {
        LocalDate hoy = Utilidades.ahora().toLocalDate();
        LocalDateTime inicioDeHoy = hoy.atStartOfDay();
        LocalDateTime finDeHoy = hoy.plusDays(1).atStartOfDay();
        LocalDateTime enSieteDias = hoy.plusDays(8).atStartOfDay();

        List<Tarea> vencidas = new ArrayList<>();
        List<Tarea> paraHoy = new ArrayList<>();
        List<Tarea> proximas = new ArrayList<>();
        for (Tarea tarea : tareaRepository.findByEstado("PENDIENTE")) {
            if (tarea.getVenceEn().isBefore(inicioDeHoy)) {
                vencidas.add(tarea);
            } else if (tarea.getVenceEn().isBefore(finDeHoy)) {
                paraHoy.add(tarea);
            } else if (tarea.getVenceEn().isBefore(enSieteDias)) {
                proximas.add(tarea);
            }
        }

        List<Map<String, Object>> saldos = new ArrayList<>();
        for (Viaje viaje : viajeRepository.findByEstado("CONFIRMADO")) {
            double saldo = calculoViajeService.saldo(viaje);
            if (saldo > 0) {
                Map<String, Object> fila = new LinkedHashMap<>();
                fila.put("idViaje", viaje.getId());
                fila.put("destino", viaje.getDestino());
                fila.put("idCliente", viaje.getIdCliente());
                fila.put("saldo", saldo);
                fila.put("fechaLimitePago", viaje.getFechaLimitePago());
                saldos.add(fila);
            }
        }

        Map<String, Object> tablero = new LinkedHashMap<>();
        tablero.put("fecha", hoy);
        tablero.put("tareasVencidas", vencidas);
        tablero.put("tareasDeHoy", paraHoy);
        tablero.put("tareasProximosSieteDias", proximas);
        tablero.put("saldosPendientes", saldos);
        return tablero;
    }

    private Tarea buscar(Integer id) {
        Optional<Tarea> tarea = tareaRepository.findById(id);
        if (tarea.isEmpty()) {
            throw new IllegalArgumentException("No existe la tarea " + id);
        }
        return tarea.get();
    }

    private void exigirManualPendiente(Tarea tarea) {
        if (!tarea.getOrigen().equals("MANUAL")) {
            throw new IllegalArgumentException("Las tareas automáticas no se modifican a mano: cambian con el viaje");
        }
        if (!tarea.getEstado().equals("PENDIENTE")) {
            throw new IllegalArgumentException("La tarea ya está " + tarea.getEstado());
        }
    }

    private void validarManual(Tarea tarea) {
        Utilidades.requerido(tarea.getTitulo(), "titulo");
        Utilidades.requerido(tarea.getVenceEn(), "venceEn");
        Utilidades.requerido(tarea.getIdResponsable(), "idResponsable");
        if (usuarioRepository.findById(tarea.getIdResponsable()).isEmpty()) {
            throw new IllegalArgumentException("No existe el usuario " + tarea.getIdResponsable());
        }
        if (tarea.getIdViaje() != null && viajeRepository.findById(tarea.getIdViaje()).isEmpty()) {
            throw new IllegalArgumentException("No existe el viaje " + tarea.getIdViaje());
        }
    }
}
