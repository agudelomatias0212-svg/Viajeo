package com.viajeo.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.viajeo.config.Zonas;
import com.viajeo.models.ReglaTarea;
import com.viajeo.models.SegmentoVuelo;
import com.viajeo.models.Servicio;
import com.viajeo.models.Tarea;
import com.viajeo.models.Trayecto;
import com.viajeo.models.Usuario;
import com.viajeo.models.Viaje;
import com.viajeo.models.enums.EstadoTarea;
import com.viajeo.models.enums.EstadoViaje;
import com.viajeo.models.enums.OrigenTarea;
import com.viajeo.models.enums.TipoServicio;
import com.viajeo.models.enums.TipoTarea;
import com.viajeo.models.enums.TipoTrayecto;
import com.viajeo.models.enums.TipoVenta;
import com.viajeo.models.enums.UnidadTiempo;
import com.viajeo.repository.ReglaTareaRepository;
import com.viajeo.repository.TareaRepository;

/**
 * Motor de tareas automáticas (Funcionalidad 2).
 *
 * Tiene UNA sola operación: sincronizar las tareas de un viaje. Los demás services la
 * llaman cada vez que algo del viaje cambia. Se puede ejecutar las veces que sea sin
 * duplicar tareas, porque cada tarea automática tiene una clave única (clave_origen).
 */
@Service
public class MotorTareasService {

    /** Hora del día en que vence el cobro del saldo (hora de Bogotá). */
    private static final LocalTime HORA_COBRO = LocalTime.of(9, 0);

    private final TareaRepository tareaRepo;
    private final ReglaTareaRepository reglaRepo;
    private final CalculoViajeService calculo;
    private final Clock reloj;

    public MotorTareasService(TareaRepository tareaRepo, ReglaTareaRepository reglaRepo,
            CalculoViajeService calculo, Clock reloj) {
        this.tareaRepo = tareaRepo;
        this.reglaRepo = reglaRepo;
        this.calculo = calculo;
        this.reloj = reloj;
    }

    /** Una tarea que debería existir según el estado actual del viaje. */
    private record Esperada(String clave, ReglaTarea regla, Instant vence, String titulo) {
    }

    /**
     * Deja las tareas automáticas del viaje como deben estar.
     *
     * @param actor quien hizo el cambio (se usa cuando el cobro se completa solo); puede ser null
     * @return las tareas creadas en esta ejecución
     */
    @Transactional
    public List<Tarea> sincronizar(Viaje viaje, Usuario actor) {
        Instant ahora = reloj.instant();
        List<Tarea> pendientes = tareaRepo.findByViajeIdAndOrigenAndEstado(
                viaje.getId(), OrigenTarea.AUTOMATICA, EstadoTarea.PENDIENTE);

        // Paso 1: viaje cancelado -> se cancelan sus automáticas pendientes.
        if (viaje.getEstado() == EstadoViaje.CANCELADO) {
            pendientes.forEach(t -> t.setEstado(EstadoTarea.CANCELADA));
            return List.of();
        }
        // Paso 2: un viaje cotizado todavía no genera tareas.
        if (viaje.getEstado() == EstadoViaje.COTIZADO) {
            return List.of();
        }

        // Paso 3: lista de tareas que deberían existir (solo con reglas activas).
        BigDecimal saldo = calculo.saldo(viaje);
        List<Esperada> esperadas = armarEsperadas(viaje, saldo);

        // Pasos 4 y 5: crear las que faltan y actualizar las que ya existen.
        List<Tarea> creadas = new ArrayList<>();
        Set<String> claves = new HashSet<>();
        for (Esperada esperada : esperadas) {
            claves.add(esperada.clave());
            // Si el vencimiento ya pasó, vence ahora para que aparezca como urgente.
            boolean yaPaso = esperada.vence().isBefore(ahora);
            Instant vence = yaPaso ? ahora : esperada.vence();

            Tarea tarea = tareaRepo.findByClaveOrigen(esperada.clave()).orElse(null);
            if (tarea == null) {
                tarea = new Tarea();
                tarea.setOrigen(OrigenTarea.AUTOMATICA);
                tarea.setClaveOrigen(esperada.clave());
                tarea.setRegla(esperada.regla());
                tarea.setViaje(viaje);
                tarea.setResponsable(viaje.getAsesor());
                tarea.setTitulo(esperada.titulo());
                tarea.setVenceEn(vence);
                tarea.setEstado(EstadoTarea.PENDIENTE);
                creadas.add(tareaRepo.save(tarea));
            } else if (tarea.getEstado() == EstadoTarea.PENDIENTE) {
                tarea.setTitulo(esperada.titulo());
                // Una tarea que ya estaba vencida conserva su hora: no "rejuvenece" con cada cambio.
                boolean yaEstabaVencida = !tarea.getVenceEn().isAfter(ahora);
                if (!(yaPaso && yaEstabaVencida)) {
                    tarea.setVenceEn(vence);
                }
            } else if (tarea.getEstado() == EstadoTarea.CANCELADA
                    || esperada.regla().getTipoTarea() == TipoTarea.COBRAR_SALDO) {
                // Vuelve a aplicar (ej. se reactivó la regla) o el viaje volvió a tener saldo: se reabre.
                tarea.setEstado(EstadoTarea.PENDIENTE);
                tarea.setTitulo(esperada.titulo());
                tarea.setVenceEn(vence);
                tarea.setCompletadaPor(null);
                tarea.setCompletadaEn(null);
            }
            // Cualquier otra tarea COMPLETADA no se toca.
        }

        // Paso 6: pendientes que ya no deberían existir.
        for (Tarea tarea : pendientes) {
            if (claves.contains(tarea.getClaveOrigen())) {
                continue;
            }
            boolean esCobro = tarea.getRegla() != null && tarea.getRegla().getTipoTarea() == TipoTarea.COBRAR_SALDO;
            if (esCobro && saldo.signum() <= 0) {
                tarea.setEstado(EstadoTarea.COMPLETADA); // el cliente terminó de pagar
                tarea.setCompletadaPor(actor != null ? actor : viaje.getAsesor());
                tarea.setCompletadaEn(ahora);
            } else {
                tarea.setEstado(EstadoTarea.CANCELADA); // ej. se eliminó el traslado
            }
        }
        return creadas;
    }

    private List<Esperada> armarEsperadas(Viaje viaje, BigDecimal saldo) {
        Map<TipoTarea, ReglaTarea> reglas = new EnumMap<>(TipoTarea.class);
        for (ReglaTarea regla : reglaRepo.findAll()) {
            if (regla.isActiva()) {
                reglas.put(regla.getTipoTarea(), regla);
            }
        }
        String cliente = viaje.getCliente().getNombres() + " " + viaje.getCliente().getApellidos();
        List<Esperada> esperadas = new ArrayList<>();

        for (Servicio servicio : viaje.getServicios()) {
            if (servicio.getTipo() == TipoServicio.VUELO) {
                for (Trayecto trayecto : servicio.getTrayectos()) {
                    if (trayecto.getSegmentos().isEmpty()) {
                        continue;
                    }
                    SegmentoVuelo primero = trayecto.getSegmentos().get(0);
                    SegmentoVuelo ultimo = trayecto.getSegmentos().get(trayecto.getSegmentos().size() - 1);
                    String ruta = primero.getOrigen().getCodigoIata() + "→" + ultimo.getDestino().getCodigoIata();
                    String tipo = trayecto.getTipo().name().toLowerCase();

                    // Un solo check-in por trayecto, con las horas de la aerolínea del primer vuelo.
                    ReglaTarea checkin = reglas.get(TipoTarea.CHECKIN);
                    if (checkin != null) {
                        Instant vence = primero.getSalidaUtc()
                                .minus(Duration.ofHours(primero.getAerolinea().getHorasCheckin()));
                        esperadas.add(new Esperada("CHECKIN:TRAYECTO:" + trayecto.getId(), checkin, vence,
                                titulo("Check-in " + tipo + " " + primero.getNumeroVuelo() + " " + ruta, cliente)));
                    }
                    // La llegada se confirma en el destino final, no en la escala. Solo ida y regreso.
                    ReglaTarea llegada = reglas.get(TipoTarea.CONFIRMAR_LLEGADA);
                    if (llegada != null && trayecto.getTipo() != TipoTrayecto.TRAMO) {
                        esperadas.add(new Esperada("CONFIRMAR_LLEGADA:TRAYECTO:" + trayecto.getId(), llegada,
                                desplazar(ultimo.getLlegadaUtc(), llegada),
                                titulo("Confirmar llegada a " + ultimo.getDestino().getCiudad() + " (" + tipo + ")", cliente)));
                    }
                }
            } else if (servicio.getTipo() == TipoServicio.HOTEL && servicio.getFechaInicio() != null) {
                ReglaTarea regla = reglas.get(TipoTarea.CONFIRMAR_HOTEL);
                if (regla != null) {
                    esperadas.add(new Esperada("CONFIRMAR_HOTEL:SERVICIO:" + servicio.getId(), regla,
                            desplazar(servicio.getFechaInicio().atZone(Zonas.BOGOTA).toInstant(), regla),
                            titulo("Confirmar hotel: " + servicio.getDescripcion(), cliente)));
                }
            } else if (servicio.getTipo() == TipoServicio.TRASLADO && servicio.getFechaInicio() != null) {
                ReglaTarea regla = reglas.get(TipoTarea.CONFIRMAR_TRASLADO);
                if (regla != null) {
                    esperadas.add(new Esperada("CONFIRMAR_TRASLADO:SERVICIO:" + servicio.getId(), regla,
                            desplazar(servicio.getFechaInicio().atZone(Zonas.BOGOTA).toInstant(), regla),
                            titulo("Confirmar traslado: " + servicio.getDescripcion(), cliente)));
                }
            }
        }

        ReglaTarea cobro = reglas.get(TipoTarea.COBRAR_SALDO);
        if (cobro != null && saldo.signum() > 0 && viaje.getFechaLimitePago() != null) {
            Instant evento = viaje.getFechaLimitePago().atTime(HORA_COBRO).atZone(Zonas.BOGOTA).toInstant();
            esperadas.add(new Esperada("COBRAR_SALDO:VIAJE:" + viaje.getId(), cobro, desplazar(evento, cobro),
                    titulo("Cobrar saldo de " + CalculoViajeService.pesos(saldo) + " (" + viaje.getDestino() + ")", cliente)));
        }

        ReglaTarea entrega = reglas.get(TipoTarea.ENTREGAR_PAQUETE);
        boolean llevaPaquete = viaje.getTipoVenta() == TipoVenta.PAQUETE || viaje.getTipoVenta() == TipoVenta.PLAN_TURISTICO;
        if (entrega != null && llevaPaquete) {
            calculo.inicio(viaje).ifPresent(inicio -> esperadas.add(
                    new Esperada("ENTREGAR_PAQUETE:VIAJE:" + viaje.getId(), entrega, desplazar(inicio, entrega),
                            titulo("Entregar paquete " + viaje.getDestino(), cliente))));
        }
        return esperadas;
    }

    /** Vencimiento = evento + desplazamiento de la regla (negativo = antes). */
    private Instant desplazar(Instant evento, ReglaTarea regla) {
        Duration desplazamiento = regla.getUnidad() == UnidadTiempo.HORAS
                ? Duration.ofHours(regla.getDesplazamiento())
                : Duration.ofDays(regla.getDesplazamiento());
        return evento.plus(desplazamiento);
    }

    private String titulo(String texto, String cliente) {
        String titulo = texto + " — " + cliente;
        return titulo.length() <= 150 ? titulo : titulo.substring(0, 150);
    }
}
