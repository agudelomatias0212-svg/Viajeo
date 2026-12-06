package com.viajeo.service;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.viajeo.dto.ServicioDto.SegmentoRequest;
import com.viajeo.dto.ServicioDto.ServicioRequest;
import com.viajeo.dto.ServicioDto.ServicioResponse;
import com.viajeo.dto.ServicioDto.TrayectoRequest;
import com.viajeo.dto.ServicioDto.TrayectoResponse;
import com.viajeo.exception.ApiException;
import com.viajeo.models.Aerolinea;
import com.viajeo.models.Aeropuerto;
import com.viajeo.models.Proveedor;
import com.viajeo.models.SegmentoVuelo;
import com.viajeo.models.Servicio;
import com.viajeo.models.Trayecto;
import com.viajeo.models.Usuario;
import com.viajeo.models.Viaje;
import com.viajeo.models.enums.EstadoViaje;
import com.viajeo.models.enums.TipoServicio;
import com.viajeo.models.enums.TipoTrayecto;
import com.viajeo.repository.AerolineaRepository;
import com.viajeo.repository.AeropuertoRepository;
import com.viajeo.repository.ProveedorRepository;
import com.viajeo.repository.ServicioRepository;
import com.viajeo.repository.TrayectoRepository;

/**
 * Servicios de un viaje y, para los vuelos, sus trayectos y segmentos.
 * Regla común: no se modifica un viaje cancelado, y después de cada cambio
 * se revisa el viaje y se ejecuta el motor de tareas.
 */
@Service
public class ServicioService {

    private final ServicioRepository servicioRepo;
    private final TrayectoRepository trayectoRepo;
    private final ProveedorRepository proveedorRepo;
    private final AerolineaRepository aerolineaRepo;
    private final AeropuertoRepository aeropuertoRepo;
    private final ViajeService viajeService;
    private final UsuarioService usuarioService;
    private final ReglasViajeService reglas;

    public ServicioService(ServicioRepository servicioRepo, TrayectoRepository trayectoRepo,
            ProveedorRepository proveedorRepo, AerolineaRepository aerolineaRepo, AeropuertoRepository aeropuertoRepo,
            ViajeService viajeService, UsuarioService usuarioService, ReglasViajeService reglas) {
        this.servicioRepo = servicioRepo;
        this.trayectoRepo = trayectoRepo;
        this.proveedorRepo = proveedorRepo;
        this.aerolineaRepo = aerolineaRepo;
        this.aeropuertoRepo = aeropuertoRepo;
        this.viajeService = viajeService;
        this.usuarioService = usuarioService;
        this.reglas = reglas;
    }

    private Servicio buscar(Long id) {
        return servicioRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("No existe el servicio " + id));
    }

    private Trayecto buscarTrayecto(Long id) {
        return trayectoRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("No existe el trayecto " + id));
    }

    // ---------- Servicios ----------

    @Transactional
    public ServicioResponse crear(Long viajeId, ServicioRequest req, Long usuarioId) {
        Viaje viaje = viajeService.buscar(viajeId);
        reglas.exigirNoCancelado(viaje);
        Servicio servicio = new Servicio();
        servicio.setViaje(viaje);
        aplicar(servicio, req);
        servicioRepo.save(servicio);
        viaje.getServicios().add(servicio);
        reglas.despuesDeCambiar(viaje, usuarioService.buscar(usuarioId));
        return ServicioResponse.de(servicio);
    }

    @Transactional
    public ServicioResponse actualizar(Long id, ServicioRequest req, Long usuarioId) {
        Servicio servicio = buscar(id);
        reglas.exigirNoCancelado(servicio.getViaje());
        aplicar(servicio, req);
        reglas.despuesDeCambiar(servicio.getViaje(), usuarioService.buscar(usuarioId));
        return ServicioResponse.de(servicio);
    }

    /** Registra lo que finalmente se pagó al proveedor (la ganancia pasa de estimada a real). */
    @Transactional
    public ServicioResponse registrarCostoReal(Long id, java.math.BigDecimal costoReal) {
        Servicio servicio = buscar(id);
        reglas.exigirNoCancelado(servicio.getViaje());
        servicio.setCostoReal(costoReal);
        return ServicioResponse.de(servicio);
    }

    /** Elimina el servicio con sus trayectos. El único seguro de un paquete confirmado no se puede quitar. */
    @Transactional
    public void eliminar(Long id, Long usuarioId) {
        Servicio servicio = buscar(id);
        Viaje viaje = servicio.getViaje();
        reglas.exigirNoCancelado(viaje);
        viaje.getServicios().remove(servicio); // orphanRemoval lo borra de la base
        reglas.despuesDeCambiar(viaje, usuarioService.buscar(usuarioId));
    }

    private void aplicar(Servicio servicio, ServicioRequest req) {
        if (!servicio.getTrayectos().isEmpty() && req.tipo() != TipoServicio.VUELO) {
            throw ApiException.regla("VUELO_CON_TRAYECTOS", "No se puede cambiar el tipo de un vuelo que ya tiene trayectos");
        }
        List<String> errores = new ArrayList<>();
        switch (req.tipo()) {
            case VUELO -> {
                // Las fechas de un vuelo salen de sus segmentos.
                servicio.setFechaInicio(null);
                servicio.setFechaFin(null);
            }
            case HOTEL -> {
                if (req.fechaInicio() == null || req.fechaFin() == null) {
                    errores.add("Un hotel necesita fecha de inicio y de fin");
                } else if (!req.fechaFin().isAfter(req.fechaInicio())) {
                    errores.add("La fecha de fin del hotel debe ser posterior a la de inicio");
                }
            }
            case TRASLADO -> {
                if (req.fechaInicio() == null) {
                    errores.add("Un traslado necesita fecha de inicio");
                }
            }
            default -> {
            }
        }
        if (req.tipo() != TipoServicio.VUELO) {
            if (req.fechaInicio() != null && req.fechaFin() != null && req.fechaFin().isBefore(req.fechaInicio())) {
                errores.add("La fecha de fin no puede ser anterior a la de inicio");
            }
            servicio.setFechaInicio(req.fechaInicio());
            servicio.setFechaFin(req.fechaFin());
        }
        if (!errores.isEmpty()) {
            throw ApiException.regla("FECHAS_INVALIDAS", "Las fechas del servicio no son válidas", errores);
        }
        if (req.proveedorId() == null) {
            servicio.setProveedor(null);
        } else {
            Proveedor proveedor = proveedorRepo.findById(req.proveedorId())
                    .orElseThrow(() -> ApiException.noEncontrado("No existe el proveedor " + req.proveedorId()));
            boolean yaLoTenia = servicio.getProveedor() != null && servicio.getProveedor().getId().equals(proveedor.getId());
            if (!proveedor.isActivo() && !yaLoTenia) {
                throw ApiException.regla("PROVEEDOR_INACTIVO", "El proveedor " + proveedor.getNombre() + " está inactivo");
            }
            servicio.setProveedor(proveedor);
        }
        servicio.setTipo(req.tipo());
        servicio.setDescripcion(req.descripcion().trim());
        servicio.setCodigoReserva(Textos.limpiar(req.codigoReserva()));
        servicio.setPrecioCliente(req.precioCliente());
        servicio.setCostoCotizado(req.costoCotizado());
        servicio.setCostoReal(req.costoReal());
    }

    // ---------- Trayectos y segmentos ----------

    /** Crea un trayecto con todos sus segmentos en una sola llamada, como aparece en el tiquete. */
    @Transactional
    public TrayectoResponse crearTrayecto(Long servicioId, TrayectoRequest req, Long usuarioId) {
        Servicio servicio = buscar(servicioId);
        Viaje viaje = servicio.getViaje();
        reglas.exigirNoCancelado(viaje);
        if (servicio.getTipo() != TipoServicio.VUELO) {
            throw ApiException.regla("SERVICIO_NO_ES_VUELO", "Solo los servicios de tipo VUELO tienen trayectos");
        }
        exigirTipoDisponible(viaje, req.tipo(), null);

        int orden = req.orden() != null ? req.orden()
                : servicio.getTrayectos().stream().mapToInt(Trayecto::getOrden).max().orElse(0) + 1;
        exigirOrdenLibre(servicio, orden, null);

        Trayecto trayecto = new Trayecto();
        trayecto.setServicio(servicio);
        trayecto.setTipo(req.tipo());
        trayecto.setOrden(orden);
        trayecto.getSegmentos().addAll(armarSegmentos(trayecto, req.segmentos()));
        trayectoRepo.save(trayecto);
        servicio.getTrayectos().add(trayecto);

        reglas.despuesDeCambiar(viaje, usuarioService.buscar(usuarioId));
        return TrayectoResponse.de(trayecto);
    }

    /** Reemplaza los segmentos del trayecto con las mismas validaciones de la creación. */
    @Transactional
    public TrayectoResponse actualizarTrayecto(Long id, TrayectoRequest req, Long usuarioId) {
        Trayecto trayecto = buscarTrayecto(id);
        Viaje viaje = trayecto.getServicio().getViaje();
        reglas.exigirNoCancelado(viaje);
        exigirTipoDisponible(viaje, req.tipo(), trayecto);
        if (req.orden() != null) {
            exigirOrdenLibre(trayecto.getServicio(), req.orden(), trayecto);
            trayecto.setOrden(req.orden());
        }
        List<SegmentoVuelo> nuevos = armarSegmentos(trayecto, req.segmentos());
        // Primero se borran los segmentos anteriores (flush) y luego se insertan los nuevos,
        // para no chocar con la restricción única (trayecto_id, orden).
        trayecto.getSegmentos().clear();
        trayectoRepo.saveAndFlush(trayecto);
        trayecto.setTipo(req.tipo());
        trayecto.getSegmentos().addAll(nuevos);
        trayectoRepo.saveAndFlush(trayecto);

        reglas.despuesDeCambiar(viaje, usuarioService.buscar(usuarioId));
        return TrayectoResponse.de(trayecto);
    }

    @Transactional
    public void eliminarTrayecto(Long id, Long usuarioId) {
        Trayecto trayecto = buscarTrayecto(id);
        Servicio servicio = trayecto.getServicio();
        Viaje viaje = servicio.getViaje();
        reglas.exigirNoCancelado(viaje);
        if (viaje.getEstado() == EstadoViaje.CONFIRMADO && servicio.getTrayectos().size() <= 1) {
            throw ApiException.regla("VUELO_SIN_TRAYECTOS",
                    "Un vuelo de un viaje confirmado debe conservar al menos un trayecto (edítalo en lugar de eliminarlo)");
        }
        servicio.getTrayectos().remove(trayecto); // orphanRemoval lo borra con sus segmentos
        reglas.despuesDeCambiar(viaje, usuarioService.buscar(usuarioId));
    }

    /** El viaje tiene como máximo un trayecto IDA y uno REGRESO (TRAMO puede haber varios). */
    private void exigirTipoDisponible(Viaje viaje, TipoTrayecto tipo, Trayecto actual) {
        if (tipo == TipoTrayecto.TRAMO) {
            return;
        }
        boolean yaExiste = viaje.getServicios().stream()
                .flatMap(s -> s.getTrayectos().stream())
                .anyMatch(t -> t.getTipo() == tipo && t != actual);
        if (yaExiste) {
            throw ApiException.regla("TRAYECTO_REPETIDO", "El viaje ya tiene un trayecto de " + tipo);
        }
    }

    private void exigirOrdenLibre(Servicio servicio, int orden, Trayecto actual) {
        boolean ocupado = servicio.getTrayectos().stream().anyMatch(t -> t.getOrden() == orden && t != actual);
        if (ocupado) {
            throw ApiException.conflicto("ORDEN_DUPLICADO", "El vuelo ya tiene un trayecto con el orden " + orden);
        }
    }

    /** Valida los segmentos y convierte cada hora local a UTC con la zona de su aeropuerto. */
    private List<SegmentoVuelo> armarSegmentos(Trayecto trayecto, List<SegmentoRequest> solicitudes) {
        List<String> errores = new ArrayList<>();
        List<SegmentoVuelo> segmentos = new ArrayList<>();
        SegmentoVuelo anterior = null;
        int numero = 0;
        for (SegmentoRequest req : solicitudes) {
            numero++;
            String etiqueta = "Segmento " + numero + ": ";
            Aerolinea aerolinea = aerolineaRepo.findById(req.aerolineaId()).orElse(null);
            Aeropuerto origen = aeropuertoRepo.findById(req.origen().toUpperCase()).orElse(null);
            Aeropuerto destino = aeropuertoRepo.findById(req.destino().toUpperCase()).orElse(null);
            if (aerolinea == null) {
                errores.add(etiqueta + "no existe la aerolínea " + req.aerolineaId());
            } else if (!aerolinea.isActiva()) {
                errores.add(etiqueta + "la aerolínea " + aerolinea.getNombre() + " está inactiva");
            }
            if (origen == null) {
                errores.add(etiqueta + "no existe el aeropuerto " + req.origen().toUpperCase());
            }
            if (destino == null) {
                errores.add(etiqueta + "no existe el aeropuerto " + req.destino().toUpperCase());
            }
            if (aerolinea == null || origen == null || destino == null) {
                anterior = null;
                continue;
            }
            if (origen.getCodigoIata().equals(destino.getCodigoIata())) {
                errores.add(etiqueta + "el origen y el destino son el mismo aeropuerto");
            }
            Instant salida = req.salidaLocal().atZone(ZoneId.of(origen.getZonaHoraria())).toInstant();
            Instant llegada = req.llegadaLocal().atZone(ZoneId.of(destino.getZonaHoraria())).toInstant();
            // Se comparan en UTC porque origen y destino pueden tener zonas horarias distintas.
            if (!llegada.isAfter(salida)) {
                errores.add(etiqueta + "la llegada debe ser posterior a la salida");
            }
            if (anterior != null) {
                if (!anterior.getDestino().getCodigoIata().equals(origen.getCodigoIata())) {
                    errores.add(etiqueta + "debe salir de " + anterior.getDestino().getCodigoIata()
                            + ", donde termina el segmento anterior");
                }
                if (!salida.isAfter(anterior.getLlegadaUtc())) {
                    errores.add(etiqueta + "debe salir después de la llegada del segmento anterior");
                }
            }
            SegmentoVuelo segmento = new SegmentoVuelo();
            segmento.setTrayecto(trayecto);
            segmento.setOrden(numero);
            segmento.setAerolinea(aerolinea);
            segmento.setNumeroVuelo(req.numeroVuelo().trim().toUpperCase());
            segmento.setOrigen(origen);
            segmento.setDestino(destino);
            segmento.setSalidaUtc(salida);
            segmento.setLlegadaUtc(llegada);
            segmentos.add(segmento);
            anterior = segmento;
        }
        if (!errores.isEmpty()) {
            throw ApiException.regla("SEGMENTOS_INVALIDOS", "Los segmentos del trayecto no son válidos", errores);
        }
        return segmentos;
    }
}
