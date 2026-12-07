package com.viajeo.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.viajeo.controller.PasajeroDto.PasajeroResponse;
import com.viajeo.controller.ServicioDto.ServicioResponse;
import com.viajeo.controller.TareaDto.TareaResponse;
import com.viajeo.controller.ViajeDto.ConfirmacionResponse;
import com.viajeo.controller.ViajeDto.Persona;
import com.viajeo.controller.ViajeDto.Resumen;
import com.viajeo.controller.ViajeDto.ViajeDetalle;
import com.viajeo.controller.ViajeDto.ViajeItem;
import com.viajeo.controller.ViajeDto.ViajeRequest;
import com.viajeo.controller.ViajeDto.ViajeUpdateRequest;
import com.viajeo.models.Cliente;
import com.viajeo.models.Pasajero;
import com.viajeo.models.Tarea;
import com.viajeo.models.Usuario;
import com.viajeo.models.Viaje;
import com.viajeo.models.enums.EstadoTarea;
import com.viajeo.models.enums.EstadoViaje;
import com.viajeo.models.enums.OrigenTarea;
import com.viajeo.repository.TareaRepository;
import com.viajeo.repository.ViajeRepository;

/** Funcionalidad 1: gestión de viajes. */
@Service
public class ViajeService {

    private final ViajeRepository viajeRepo;
    private final TareaRepository tareaRepo;
    private final ClienteService clienteService;
    private final PasajeroService pasajeroService;
    private final UsuarioService usuarioService;
    private final CalculoViajeService calculo;
    private final ReglasViajeService reglas;
    private final Clock reloj;

    public ViajeService(ViajeRepository viajeRepo, TareaRepository tareaRepo, ClienteService clienteService,
            PasajeroService pasajeroService, UsuarioService usuarioService, CalculoViajeService calculo,
            ReglasViajeService reglas, Clock reloj) {
        this.viajeRepo = viajeRepo;
        this.tareaRepo = tareaRepo;
        this.clienteService = clienteService;
        this.pasajeroService = pasajeroService;
        this.usuarioService = usuarioService;
        this.calculo = calculo;
        this.reglas = reglas;
        this.reloj = reloj;
    }

    /** Uso interno de otros services. */
    public Viaje buscar(Long id) {
        return viajeRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("No existe el viaje " + id));
    }

    /** Crea el viaje en estado COTIZADO. Todavía no genera tareas. */
    @Transactional
    public ViajeDetalle crear(ViajeRequest req, Long usuarioId) {
        Viaje viaje = new Viaje();
        viaje.setCliente(clienteService.buscar(req.clienteId()));
        viaje.setPasajeros(buscarPasajeros(req.pasajeroIds()));
        viaje.setAsesor(asesorActivo(req.asesorId() != null ? req.asesorId() : usuarioId));
        viaje.setTipoVenta(req.tipoVenta());
        viaje.setDestino(req.destino().trim());
        viaje.setFechaLimitePago(req.fechaLimitePago());
        viaje.setCargoAsesoria(req.cargoAsesoria() != null ? req.cargoAsesoria() : BigDecimal.ZERO);
        viaje.setUrlCarpetaDrive(Textos.limpiar(req.urlCarpetaDrive()));
        viaje.setObservaciones(Textos.limpiar(req.observaciones()));
        viaje.setEstado(EstadoViaje.COTIZADO);
        return detalle(viajeRepo.save(viaje));
    }

    @Transactional(readOnly = true)
    public List<ViajeItem> listar(EstadoViaje estado, Long clienteId, Long asesorId) {
        return viajeRepo.findAll().stream()
                .filter(v -> estado == null || v.getEstado() == estado)
                .filter(v -> clienteId == null || v.getCliente().getId().equals(clienteId))
                .filter(v -> asesorId == null || v.getAsesor().getId().equals(asesorId))
                .sorted(Comparator.comparing(Viaje::getId).reversed())
                .map(this::item)
                .toList();
    }

    @Transactional(readOnly = true)
    public ViajeDetalle obtener(Long id) {
        return detalle(buscar(id));
    }

    @Transactional
    public ViajeDetalle actualizar(Long id, ViajeUpdateRequest req, Long usuarioId) {
        Viaje viaje = buscar(id);
        reglas.exigirNoCancelado(viaje);
        if (req.asesorId() != null && !req.asesorId().equals(viaje.getAsesor().getId())) {
            Usuario anterior = viaje.getAsesor();
            Usuario nuevo = asesorActivo(req.asesorId());
            viaje.setAsesor(nuevo);
            // Las tareas automáticas pendientes que tenía el asesor anterior pasan al nuevo.
            tareaRepo.findByViajeIdAndOrigenAndEstado(id, OrigenTarea.AUTOMATICA, EstadoTarea.PENDIENTE).stream()
                    .filter(t -> t.getResponsable().getId().equals(anterior.getId()))
                    .forEach(t -> t.setResponsable(nuevo));
        }
        viaje.setTipoVenta(req.tipoVenta());
        viaje.setDestino(req.destino().trim());
        viaje.setFechaLimitePago(req.fechaLimitePago());
        viaje.setCargoAsesoria(req.cargoAsesoria());
        viaje.setUrlCarpetaDrive(Textos.limpiar(req.urlCarpetaDrive()));
        viaje.setObservaciones(Textos.limpiar(req.observaciones()));
        reglas.despuesDeCambiar(viaje, usuarioService.buscar(usuarioId));
        return detalle(viaje);
    }

    @Transactional
    public ViajeDetalle reemplazarPasajeros(Long id, List<Long> pasajeroIds, Long usuarioId) {
        Viaje viaje = buscar(id);
        reglas.exigirNoCancelado(viaje);
        Set<Pasajero> nuevos = buscarPasajeros(pasajeroIds);
        viaje.getPasajeros().clear();
        viaje.getPasajeros().addAll(nuevos);
        reglas.despuesDeCambiar(viaje, usuarioService.buscar(usuarioId));
        return detalle(viaje);
    }

    /** Pasa el viaje a CONFIRMADO y genera sus tareas automáticas. */
    @Transactional
    public ConfirmacionResponse confirmar(Long id, Long usuarioId) {
        Viaje viaje = buscar(id);
        if (viaje.getEstado() != EstadoViaje.COTIZADO) {
            throw ApiException.regla("ESTADO_INVALIDO",
                    "Solo se puede confirmar un viaje cotizado (este está " + viaje.getEstado() + ")");
        }
        // Se devuelve la lista completa de lo que falta, no solo el primer error.
        List<String> faltantes = reglas.faltantes(viaje, true);
        if (!faltantes.isEmpty()) {
            throw ApiException.regla("VIAJE_INCOMPLETO", "El viaje no se puede confirmar todavía", faltantes);
        }
        viaje.setEstado(EstadoViaje.CONFIRMADO);
        viaje.setFechaConfirmacion(reloj.instant());
        List<Tarea> creadas = reglas.despuesDeCambiar(viaje, usuarioService.buscar(usuarioId));
        Instant ahora = reloj.instant();
        List<TareaResponse> tareas = creadas.stream()
                .sorted(Comparator.comparing(Tarea::getVenceEn))
                .map(t -> TareaResponse.de(t, ahora))
                .toList();
        return new ConfirmacionResponse(detalle(viaje), tareas);
    }

    /** Cancela el viaje y sus tareas automáticas pendientes. Los abonos se conservan. */
    @Transactional
    public ViajeDetalle cancelar(Long id, Long usuarioId) {
        Viaje viaje = buscar(id);
        reglas.exigirNoCancelado(viaje);
        viaje.setEstado(EstadoViaje.CANCELADO);
        viaje.setFechaCancelacion(reloj.instant());
        reglas.despuesDeCambiar(viaje, usuarioService.buscar(usuarioId));
        return detalle(viaje);
    }

    // ---------- apoyo ----------

    private Usuario asesorActivo(Long id) {
        Usuario asesor = usuarioService.buscar(id);
        if (!asesor.isActivo()) {
            throw ApiException.regla("ASESOR_INACTIVO", "El asesor indicado no está activo");
        }
        return asesor;
    }

    private Set<Pasajero> buscarPasajeros(List<Long> ids) {
        Set<Pasajero> pasajeros = new LinkedHashSet<>();
        for (Long pasajeroId : new LinkedHashSet<>(ids)) {
            pasajeros.add(pasajeroService.buscar(pasajeroId));
        }
        return pasajeros;
    }

    public Persona persona(Cliente c) {
        return new Persona(c.getId(), c.getNombres() + " " + c.getApellidos(), c.getTelefono());
    }

    private Persona persona(Usuario u) {
        return new Persona(u.getId(), u.getNombres() + " " + u.getApellidos(), null);
    }

    public ViajeItem item(Viaje v) {
        Resumen r = calculo.resumen(v);
        return new ViajeItem(v.getId(), v.getDestino(), v.getTipoVenta(), v.getEstado(), r.estadoMostrado(),
                persona(v.getCliente()), persona(v.getAsesor()), r.total(), r.saldo(), r.fechaInicio(),
                v.getFechaLimitePago());
    }

    /** Arma la respuesta completa del viaje. Debe llamarse dentro de una transacción. */
    public ViajeDetalle detalle(Viaje v) {
        List<PasajeroResponse> pasajeros = v.getPasajeros().stream()
                .sorted(Comparator.comparing(Pasajero::getId))
                .map(PasajeroResponse::de).toList();
        List<ServicioResponse> servicios = v.getServicios().stream()
                .sorted(Comparator.comparing(s -> s.getId() == null ? Long.MAX_VALUE : s.getId()))
                .map(ServicioResponse::de).toList();
        return new ViajeDetalle(v.getId(), v.getEstado(), v.getTipoVenta(), v.getDestino(), persona(v.getCliente()),
                persona(v.getAsesor()), v.getFechaLimitePago(), v.getCargoAsesoria(), v.getUrlCarpetaDrive(),
                v.getObservaciones(), v.getFechaCreacion(), v.getFechaConfirmacion(), v.getFechaCancelacion(),
                pasajeros, servicios, calculo.resumen(v));
    }
}
