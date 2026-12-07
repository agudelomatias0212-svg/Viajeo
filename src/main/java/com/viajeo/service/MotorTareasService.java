package com.viajeo.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.Aerolinea;
import com.viajeo.models.Aeropuerto;
import com.viajeo.models.Cliente;
import com.viajeo.models.ReglaTarea;
import com.viajeo.models.SegmentoVuelo;
import com.viajeo.models.Servicio;
import com.viajeo.models.Tarea;
import com.viajeo.models.Trayecto;
import com.viajeo.models.Viaje;
import com.viajeo.repository.AerolineaRepository;
import com.viajeo.repository.AeropuertoRepository;
import com.viajeo.repository.ClienteRepository;
import com.viajeo.repository.ReglaTareaRepository;
import com.viajeo.repository.SegmentoVueloRepository;
import com.viajeo.repository.ServicioRepository;
import com.viajeo.repository.TareaRepository;
import com.viajeo.repository.TrayectoRepository;

// Funcionalidad 2: tareas automáticas.
// Tiene una sola operación, sincronizar, que deja las tareas de un viaje como deben estar.
// Se puede ejecutar muchas veces sin duplicar tareas, porque cada tarea automática tiene
// una clave única (clave_origen), por ejemplo "CHECKIN:TRAYECTO:12".
@Service
public class MotorTareasService {
    private final TareaRepository tareaRepository;
    private final ReglaTareaRepository reglaTareaRepository;
    private final ServicioRepository servicioRepository;
    private final TrayectoRepository trayectoRepository;
    private final SegmentoVueloRepository segmentoRepository;
    private final AerolineaRepository aerolineaRepository;
    private final AeropuertoRepository aeropuertoRepository;
    private final ClienteRepository clienteRepository;
    private final CalculoViajeService calculoViajeService;

    @Autowired
    public MotorTareasService(TareaRepository tareaRepository, ReglaTareaRepository reglaTareaRepository,
            ServicioRepository servicioRepository, TrayectoRepository trayectoRepository,
            SegmentoVueloRepository segmentoRepository, AerolineaRepository aerolineaRepository,
            AeropuertoRepository aeropuertoRepository, ClienteRepository clienteRepository,
            CalculoViajeService calculoViajeService) {
        this.tareaRepository = tareaRepository;
        this.reglaTareaRepository = reglaTareaRepository;
        this.servicioRepository = servicioRepository;
        this.trayectoRepository = trayectoRepository;
        this.segmentoRepository = segmentoRepository;
        this.aerolineaRepository = aerolineaRepository;
        this.aeropuertoRepository = aeropuertoRepository;
        this.clienteRepository = clienteRepository;
        this.calculoViajeService = calculoViajeService;
    }

    // idUsuario es quien hizo el cambio (se usa cuando el cobro se completa solo); puede ser null.
    // Devuelve las tareas que se crearon en esta ejecución.
    public List<Tarea> sincronizar(Viaje viaje, Integer idUsuario) {
        LocalDateTime ahora = Utilidades.ahora();
        List<Tarea> creadas = new ArrayList<>();

        // Tareas automáticas del viaje que siguen pendientes.
        List<Tarea> pendientes = new ArrayList<>();
        for (Tarea tarea : tareaRepository.findByIdViaje(viaje.getId())) {
            if (tarea.getOrigen().equals("AUTOMATICA") && tarea.getEstado().equals("PENDIENTE")) {
                pendientes.add(tarea);
            }
        }

        // Paso 1: si el viaje se canceló, se cancelan sus tareas automáticas pendientes.
        if (viaje.getEstado().equals("CANCELADO")) {
            for (Tarea tarea : pendientes) {
                tarea.setEstado("CANCELADA");
                tareaRepository.update(tarea);
            }
            return creadas;
        }

        // Paso 2: un viaje cotizado todavía no genera tareas.
        if (viaje.getEstado().equals("COTIZADO")) {
            return creadas;
        }

        // Paso 3: lista de las tareas que deberían existir según el viaje como está hoy.
        double saldo = calculoViajeService.saldo(viaje);
        List<Tarea> esperadas = armarEsperadas(viaje, saldo);

        // Pasos 4 y 5: se crean las que faltan y se actualizan las que ya existen.
        List<String> claves = new ArrayList<>();
        for (Tarea esperada : esperadas) {
            claves.add(esperada.getClaveOrigen());
            // Si la fecha ya pasó, la tarea vence ahora para que aparezca como urgente.
            boolean yaPaso = esperada.getVenceEn().isBefore(ahora);
            LocalDateTime vence = yaPaso ? ahora : esperada.getVenceEn();

            Optional<Tarea> optionalTarea = tareaRepository.findByClaveOrigen(esperada.getClaveOrigen());
            if (optionalTarea.isEmpty()) {
                esperada.setVenceEn(vence);
                esperada.setFechaCreacion(ahora);
                creadas.add(tareaRepository.create(esperada));
            } else {
                Tarea tarea = optionalTarea.get();
                boolean esCobro = tarea.getClaveOrigen().startsWith("COBRAR_SALDO");
                if (tarea.getEstado().equals("PENDIENTE")) {
                    tarea.setTitulo(esperada.getTitulo());
                    // Una tarea que ya estaba vencida conserva su hora: no "rejuvenece" con cada cambio.
                    boolean yaEstabaVencida = !tarea.getVenceEn().isAfter(ahora);
                    if (!(yaPaso && yaEstabaVencida)) {
                        tarea.setVenceEn(vence);
                    }
                    tareaRepository.update(tarea);
                } else if (tarea.getEstado().equals("CANCELADA") || esCobro) {
                    // Vuelve a aplicar (por ejemplo, el viaje volvió a tener saldo): se reabre.
                    tarea.setEstado("PENDIENTE");
                    tarea.setTitulo(esperada.getTitulo());
                    tarea.setVenceEn(vence);
                    tarea.setCompletadaPor(null);
                    tarea.setCompletadaEn(null);
                    tareaRepository.update(tarea);
                }
                // Cualquier otra tarea COMPLETADA no se toca.
            }
        }

        // Paso 6: tareas pendientes que ya no deberían existir.
        for (Tarea tarea : pendientes) {
            if (claves.contains(tarea.getClaveOrigen())) {
                continue;
            }
            boolean esCobro = tarea.getClaveOrigen().startsWith("COBRAR_SALDO");
            if (esCobro && saldo <= 0) {
                // El cliente terminó de pagar: el cobro se completa solo.
                tarea.setEstado("COMPLETADA");
                tarea.setCompletadaPor(idUsuario != null ? idUsuario : viaje.getIdAsesor());
                tarea.setCompletadaEn(ahora);
            } else {
                // Por ejemplo, se eliminó el traslado: su tarea se cancela.
                tarea.setEstado("CANCELADA");
            }
            tareaRepository.update(tarea);
        }
        return creadas;
    }

    // Recorre el viaje y arma las tareas que le corresponden. Solo se usan las reglas activas.
    private List<Tarea> armarEsperadas(Viaje viaje, double saldo) {
        List<Tarea> esperadas = new ArrayList<>();
        String cliente = "";
        Optional<Cliente> optionalCliente = clienteRepository.findById(viaje.getIdCliente());
        if (optionalCliente.isPresent()) {
            cliente = optionalCliente.get().getNombres() + " " + optionalCliente.get().getApellidos();
        }

        ReglaTarea reglaCheckin = reglaActiva("CHECKIN");
        ReglaTarea reglaLlegada = reglaActiva("CONFIRMAR_LLEGADA");
        ReglaTarea reglaHotel = reglaActiva("CONFIRMAR_HOTEL");
        ReglaTarea reglaTraslado = reglaActiva("CONFIRMAR_TRASLADO");
        ReglaTarea reglaCobro = reglaActiva("COBRAR_SALDO");
        ReglaTarea reglaEntrega = reglaActiva("ENTREGAR_PAQUETE");

        for (Servicio servicio : servicioRepository.findByIdViaje(viaje.getId())) {
            if (servicio.getTipo().equals("VUELO")) {
                for (Trayecto trayecto : trayectoRepository.findByIdServicio(servicio.getId())) {
                    List<SegmentoVuelo> segmentos = segmentoRepository.findByIdTrayecto(trayecto.getId());
                    if (segmentos.isEmpty()) {
                        continue;
                    }
                    SegmentoVuelo primero = segmentos.get(0);
                    SegmentoVuelo ultimo = segmentos.get(segmentos.size() - 1);
                    String ruta = primero.getOrigen() + "→" + ultimo.getDestino();
                    String tipo = trayecto.getTipo().toLowerCase();

                    // Un solo check-in por trayecto, con las horas de la aerolínea del primer vuelo.
                    if (reglaCheckin != null) {
                        int horas = Math.abs(reglaCheckin.getDesplazamiento());
                        Optional<Aerolinea> aerolinea = aerolineaRepository.findById(primero.getIdAerolinea());
                        if (aerolinea.isPresent()) {
                            horas = aerolinea.get().getHorasCheckin();
                        }
                        LocalDateTime salida = calculoViajeService.enHoraDeColombia(primero.getSalida(), primero.getOrigen());
                        esperadas.add(nueva(viaje, reglaCheckin, "CHECKIN:TRAYECTO:" + trayecto.getId(),
                                salida.minusHours(horas),
                                "Check-in " + tipo + " " + primero.getNumeroVuelo() + " " + ruta, cliente));
                    }

                    // La llegada se confirma en el destino final, no en la escala. Solo en ida y regreso.
                    if (reglaLlegada != null && !trayecto.getTipo().equals("TRAMO")) {
                        String ciudad = ultimo.getDestino();
                        Optional<Aeropuerto> aeropuerto = aeropuertoRepository.findById(ultimo.getDestino());
                        if (aeropuerto.isPresent()) {
                            ciudad = aeropuerto.get().getCiudad();
                        }
                        LocalDateTime llegada = calculoViajeService.enHoraDeColombia(ultimo.getLlegada(), ultimo.getDestino());
                        esperadas.add(nueva(viaje, reglaLlegada, "CONFIRMAR_LLEGADA:TRAYECTO:" + trayecto.getId(),
                                desplazar(llegada, reglaLlegada),
                                "Confirmar llegada a " + ciudad + " (" + tipo + ")", cliente));
                    }
                }
            } else if (servicio.getTipo().equals("HOTEL") && servicio.getFechaInicio() != null && reglaHotel != null) {
                esperadas.add(nueva(viaje, reglaHotel, "CONFIRMAR_HOTEL:SERVICIO:" + servicio.getId(),
                        desplazar(servicio.getFechaInicio(), reglaHotel),
                        "Confirmar hotel: " + servicio.getDescripcion(), cliente));
            } else if (servicio.getTipo().equals("TRASLADO") && servicio.getFechaInicio() != null && reglaTraslado != null) {
                esperadas.add(nueva(viaje, reglaTraslado, "CONFIRMAR_TRASLADO:SERVICIO:" + servicio.getId(),
                        desplazar(servicio.getFechaInicio(), reglaTraslado),
                        "Confirmar traslado: " + servicio.getDescripcion(), cliente));
            }
        }

        // Cobro del saldo: solo si todavía se debe plata. Vence a las 9:00 a. m.
        if (reglaCobro != null && saldo > 0 && viaje.getFechaLimitePago() != null) {
            LocalDateTime limite = viaje.getFechaLimitePago().atTime(9, 0);
            esperadas.add(nueva(viaje, reglaCobro, "COBRAR_SALDO:VIAJE:" + viaje.getId(),
                    desplazar(limite, reglaCobro),
                    "Cobrar saldo de " + Utilidades.pesos(saldo) + " (" + viaje.getDestino() + ")", cliente));
        }

        // Entrega del paquete: solo en paquetes y planes turísticos, contando desde el inicio del viaje.
        boolean llevaPaquete = viaje.getTipoVenta().equals("PAQUETE") || viaje.getTipoVenta().equals("PLAN_TURISTICO");
        LocalDateTime inicio = calculoViajeService.inicio(viaje);
        if (reglaEntrega != null && llevaPaquete && inicio != null) {
            esperadas.add(nueva(viaje, reglaEntrega, "ENTREGAR_PAQUETE:VIAJE:" + viaje.getId(),
                    desplazar(inicio, reglaEntrega),
                    "Entregar paquete " + viaje.getDestino(), cliente));
        }
        return esperadas;
    }

    // Devuelve la regla de ese tipo si existe y está activa; si no, null.
    private ReglaTarea reglaActiva(String tipoTarea) {
        Optional<ReglaTarea> regla = reglaTareaRepository.findByTipoTarea(tipoTarea);
        if (regla.isPresent() && regla.get().getActiva()) {
            return regla.get();
        }
        return null;
    }

    // Vencimiento = fecha del evento + desplazamiento de la regla (negativo = antes).
    private LocalDateTime desplazar(LocalDateTime evento, ReglaTarea regla) {
        if (regla.getUnidad().equals("HORAS")) {
            return evento.plusHours(regla.getDesplazamiento());
        }
        return evento.plusDays(regla.getDesplazamiento());
    }

    private Tarea nueva(Viaje viaje, ReglaTarea regla, String clave, LocalDateTime vence, String texto, String cliente) {
        Tarea tarea = new Tarea();
        tarea.setOrigen("AUTOMATICA");
        tarea.setEstado("PENDIENTE");
        tarea.setClaveOrigen(clave);
        tarea.setIdRegla(regla.getId());
        tarea.setIdViaje(viaje.getId());
        tarea.setIdCliente(viaje.getIdCliente());
        tarea.setIdResponsable(viaje.getIdAsesor());
        tarea.setVenceEn(vence);
        tarea.setTitulo(texto + " — " + cliente);
        return tarea;
    }
}
