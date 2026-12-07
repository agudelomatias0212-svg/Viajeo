package com.viajeo.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.viajeo.config.Zonas;
import com.viajeo.dto.TareaDto.TareaRequest;
import com.viajeo.dto.TareaDto.TareaResponse;
import com.viajeo.dto.TareaDto.TareaUpdateRequest;
import com.viajeo.exception.ApiException;
import com.viajeo.models.Tarea;
import com.viajeo.models.Usuario;
import com.viajeo.models.enums.EstadoTarea;
import com.viajeo.models.enums.MedioEntrega;
import com.viajeo.models.enums.OrigenTarea;
import com.viajeo.models.enums.TipoTarea;
import com.viajeo.repository.TareaRepository;

/** Funcionalidad 2: lista compartida de tareas (automáticas y manuales). */
@Service
public class TareaService {

    private final TareaRepository tareaRepo;
    private final UsuarioService usuarioService;
    private final ViajeService viajeService;
    private final ClienteService clienteService;
    private final CalculoViajeService calculo;
    private final ReglasViajeService reglas;
    private final Clock reloj;

    public TareaService(TareaRepository tareaRepo, UsuarioService usuarioService, ViajeService viajeService,
            ClienteService clienteService, CalculoViajeService calculo, ReglasViajeService reglas, Clock reloj) {
        this.tareaRepo = tareaRepo;
        this.usuarioService = usuarioService;
        this.viajeService = viajeService;
        this.clienteService = clienteService;
        this.calculo = calculo;
        this.reglas = reglas;
        this.reloj = reloj;
    }

    private Tarea buscar(Long id) {
        return tareaRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("No existe la tarea " + id));
    }

    /** Lista compartida (RF21), ordenada por vencimiento: las vencidas quedan primero. */
    @Transactional(readOnly = true)
    public List<TareaResponse> listar(String vista, EstadoTarea estado, Long usuarioId) {
        EstadoTarea filtro = estado != null ? estado : EstadoTarea.PENDIENTE;
        List<Tarea> tareas;
        if (vista == null || vista.equalsIgnoreCase("todas")) {
            tareas = tareaRepo.findByEstadoOrderByVenceEnAsc(filtro);
        } else if (vista.equalsIgnoreCase("mias")) {
            tareas = tareaRepo.findByResponsableIdAndEstadoOrderByVenceEnAsc(usuarioId, filtro);
        } else {
            throw ApiException.solicitudInvalida("PARAMETRO_INVALIDO", "vista debe ser 'mias' o 'todas'");
        }
        return responder(tareas);
    }

    /** Todas las tareas de un viaje, en cualquier estado. */
    @Transactional(readOnly = true)
    public List<TareaResponse> delViaje(Long viajeId) {
        viajeService.buscar(viajeId);
        return responder(tareaRepo.findByViajeIdOrderByVenceEnAsc(viajeId));
    }

    /** Mis pendientes que vencen hoy (hora de Bogotá) más todas mis vencidas. */
    @Transactional(readOnly = true)
    public List<TareaResponse> hoy(Long usuarioId) {
        Instant finDeHoy = LocalDate.now(reloj.withZone(Zonas.BOGOTA)).plusDays(1)
                .atStartOfDay(Zonas.BOGOTA).toInstant();
        return responder(tareaRepo.findByResponsableIdAndEstadoAndVenceEnBeforeOrderByVenceEnAsc(
                usuarioId, EstadoTarea.PENDIENTE, finDeHoy));
    }

    /** Pendientes de todos que vencen en las próximas 24 horas, más las ya vencidas (RF19). */
    @Transactional(readOnly = true)
    public List<TareaResponse> alertas() {
        Instant limite = reloj.instant().plus(Duration.ofHours(24));
        return responder(tareaRepo.findByEstadoAndVenceEnBeforeOrderByVenceEnAsc(EstadoTarea.PENDIENTE, limite));
    }

    @Transactional
    public TareaResponse crear(TareaRequest req, Long usuarioId) {
        if (req.viajeId() != null && req.clienteId() != null) {
            throw ApiException.regla("VIAJE_O_CLIENTE",
                    "La tarea se liga a un viaje o a un cliente, no a los dos (el viaje ya tiene su cliente)");
        }
        Tarea tarea = new Tarea();
        tarea.setOrigen(OrigenTarea.MANUAL);
        tarea.setTitulo(req.titulo().trim());
        tarea.setDescripcion(Textos.limpiar(req.descripcion()));
        tarea.setVenceEn(req.venceEn().atZone(Zonas.BOGOTA).toInstant());
        tarea.setResponsable(responsableActivo(req.responsableId() != null ? req.responsableId() : usuarioId));
        if (req.viajeId() != null) {
            tarea.setViaje(viajeService.buscar(req.viajeId()));
            reglas.exigirNoCancelado(tarea.getViaje());
        }
        if (req.clienteId() != null) {
            tarea.setCliente(clienteService.buscar(req.clienteId()));
        }
        tarea.setEstado(EstadoTarea.PENDIENTE);
        return TareaResponse.de(tareaRepo.save(tarea), reloj.instant());
    }

    /** Manuales: se edita todo. Automáticas: solo responsable y descripción (el vencimiento lo controla el motor). */
    @Transactional
    public TareaResponse actualizar(Long id, TareaUpdateRequest req) {
        Tarea tarea = buscar(id);
        exigirPendiente(tarea);
        if (req.responsableId() != null) {
            tarea.setResponsable(responsableActivo(req.responsableId()));
        }
        tarea.setDescripcion(Textos.limpiar(req.descripcion()));
        if (tarea.getOrigen() == OrigenTarea.MANUAL) {
            if (Textos.limpiar(req.titulo()) != null) {
                tarea.setTitulo(req.titulo().trim());
            }
            if (req.venceEn() != null) {
                tarea.setVenceEn(req.venceEn().atZone(Zonas.BOGOTA).toInstant());
            }
        }
        return TareaResponse.de(tarea, reloj.instant());
    }

    /** Solo manuales (RF17). Las automáticas se cancelan solas cuando dejan de aplicar. */
    @Transactional
    public void eliminar(Long id) {
        Tarea tarea = buscar(id);
        if (tarea.getOrigen() == OrigenTarea.AUTOMATICA) {
            throw ApiException.regla("TAREA_AUTOMATICA",
                    "Las tareas automáticas no se eliminan: se cancelan solas cuando dejan de aplicar");
        }
        tareaRepo.delete(tarea);
    }

    /** Marca la tarea como hecha y guarda quién y cuándo (RF18). */
    @Transactional
    public TareaResponse completar(Long id, MedioEntrega medioEntrega, Long usuarioId) {
        Tarea tarea = buscar(id);
        exigirPendiente(tarea);
        TipoTarea tipo = tarea.getRegla() == null ? null : tarea.getRegla().getTipoTarea();
        if (tipo == TipoTarea.ENTREGAR_PAQUETE) {
            if (medioEntrega == null) {
                throw ApiException.regla("MEDIO_ENTREGA_REQUERIDO",
                        "Indica cómo se entregó el paquete: FISICO, DIGITAL o AMBOS");
            }
            tarea.setMedioEntrega(medioEntrega);
        }
        if (tipo == TipoTarea.COBRAR_SALDO && calculo.saldo(tarea.getViaje()).signum() > 0) {
            throw ApiException.regla("SALDO_PENDIENTE",
                    "El viaje todavía tiene saldo: registra el abono y esta tarea se completa sola");
        }
        Usuario usuario = usuarioService.buscar(usuarioId);
        tarea.setEstado(EstadoTarea.COMPLETADA);
        tarea.setCompletadaPor(usuario);
        tarea.setCompletadaEn(reloj.instant());
        return TareaResponse.de(tarea, reloj.instant());
    }

    private void exigirPendiente(Tarea tarea) {
        if (tarea.getEstado() != EstadoTarea.PENDIENTE) {
            throw ApiException.regla("TAREA_NO_PENDIENTE", "La tarea ya está " + tarea.getEstado());
        }
    }

    private Usuario responsableActivo(Long id) {
        Usuario responsable = usuarioService.buscar(id);
        if (!responsable.isActivo()) {
            throw ApiException.regla("RESPONSABLE_INACTIVO", "El responsable indicado no está activo");
        }
        return responsable;
    }

    private List<TareaResponse> responder(List<Tarea> tareas) {
        Instant ahora = reloj.instant();
        return tareas.stream().map(t -> TareaResponse.de(t, ahora)).toList();
    }
}
