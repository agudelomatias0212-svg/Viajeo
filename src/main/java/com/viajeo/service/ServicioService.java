package com.viajeo.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.SegmentoVuelo;
import com.viajeo.models.Servicio;
import com.viajeo.models.Trayecto;
import com.viajeo.models.Viaje;
import com.viajeo.repository.AerolineaRepository;
import com.viajeo.repository.AeropuertoRepository;
import com.viajeo.repository.ProveedorRepository;
import com.viajeo.repository.SegmentoVueloRepository;
import com.viajeo.repository.ServicioRepository;
import com.viajeo.repository.TrayectoRepository;
import com.viajeo.repository.ViajeRepository;

// Servicios de un viaje (vuelo, hotel, traslado, seguro...). Un vuelo se divide en trayectos
// (ida, regreso) y cada trayecto en segmentos (un segmento por cada avión que se toma).
@Service
public class ServicioService {
    private static final List<String> TIPOS_SERVICIO = List.of("VUELO", "HOTEL", "TRASLADO", "SEGURO", "ACTIVIDAD", "OTRO");
    private static final List<String> TIPOS_TRAYECTO = List.of("IDA", "REGRESO", "TRAMO");

    private final ServicioRepository servicioRepository;
    private final TrayectoRepository trayectoRepository;
    private final SegmentoVueloRepository segmentoRepository;
    private final ViajeRepository viajeRepository;
    private final ProveedorRepository proveedorRepository;
    private final AerolineaRepository aerolineaRepository;
    private final AeropuertoRepository aeropuertoRepository;
    private final CalculoViajeService calculoViajeService;
    private final ReglasViajeService reglasViajeService;
    private final MotorTareasService motorTareasService;

    @Autowired
    public ServicioService(ServicioRepository servicioRepository, TrayectoRepository trayectoRepository,
            SegmentoVueloRepository segmentoRepository, ViajeRepository viajeRepository,
            ProveedorRepository proveedorRepository, AerolineaRepository aerolineaRepository,
            AeropuertoRepository aeropuertoRepository, CalculoViajeService calculoViajeService,
            ReglasViajeService reglasViajeService, MotorTareasService motorTareasService) {
        this.servicioRepository = servicioRepository;
        this.trayectoRepository = trayectoRepository;
        this.segmentoRepository = segmentoRepository;
        this.viajeRepository = viajeRepository;
        this.proveedorRepository = proveedorRepository;
        this.aerolineaRepository = aerolineaRepository;
        this.aeropuertoRepository = aeropuertoRepository;
        this.calculoViajeService = calculoViajeService;
        this.reglasViajeService = reglasViajeService;
        this.motorTareasService = motorTareasService;
    }

    // --- Servicios ---

    public List<Servicio> getByViaje(Integer idViaje) {
        return servicioRepository.findByIdViaje(idViaje);
    }

    public Optional<Servicio> getById(Integer id) {
        return servicioRepository.findById(id);
    }

    public Servicio create(Integer idViaje, Servicio servicio) {
        Viaje viaje = viajeEditable(idViaje);
        servicio.setId(null);
        servicio.setIdViaje(idViaje);
        validar(servicio);
        Servicio guardado = servicioRepository.create(servicio);
        motorTareasService.sincronizar(viaje, null);
        return guardado;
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
        double saldoNuevo = calculoViajeService.saldo(viaje) - actual.getPrecioCliente() + servicio.getPrecioCliente();
        if (saldoNuevo < 0) {
            throw new IllegalArgumentException("El total del viaje quedaría por debajo de lo que el cliente ya abonó");
        }
        Servicio guardado = servicioRepository.update(servicio);
        motorTareasService.sincronizar(viaje, null);
        return Optional.of(guardado);
    }

    public boolean delete(Integer id) {
        Optional<Servicio> optionalActual = servicioRepository.findById(id);
        if (optionalActual.isEmpty()) {
            return false;
        }
        Servicio actual = optionalActual.get();
        Viaje viaje = viajeEditable(actual.getIdViaje());
        if (calculoViajeService.saldo(viaje) - actual.getPrecioCliente() < 0) {
            throw new IllegalArgumentException("El total del viaje quedaría por debajo de lo que el cliente ya abonó");
        }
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
            if (actual.getTipo().equals("SEGURO") && seguros == 1 && reglasViajeService.llevaPaquete(viaje)) {
                throw new IllegalArgumentException("Un paquete o plan turístico confirmado debe conservar el seguro");
            }
        }
        // Primero se borra lo que depende del servicio: segmentos y trayectos.
        for (Trayecto trayecto : trayectoRepository.findByIdServicio(id)) {
            for (SegmentoVuelo segmento : segmentoRepository.findByIdTrayecto(trayecto.getId())) {
                segmentoRepository.delete(segmento.getId());
            }
            trayectoRepository.delete(trayecto.getId());
        }
        servicioRepository.delete(id);
        motorTareasService.sincronizar(viaje, null);
        return true;
    }

    // --- Trayectos (solo en servicios de tipo VUELO) ---

    public List<Trayecto> getTrayectos(Integer idServicio) {
        return trayectoRepository.findByIdServicio(idServicio);
    }

    public Trayecto createTrayecto(Integer idServicio, Trayecto trayecto) {
        Servicio servicio = buscarServicio(idServicio);
        viajeEditable(servicio.getIdViaje());
        if (!servicio.getTipo().equals("VUELO")) {
            throw new IllegalArgumentException("Solo los servicios de tipo VUELO tienen trayectos");
        }
        Utilidades.opcion(trayecto.getTipo(), "tipo", TIPOS_TRAYECTO);
        trayecto.setId(null);
        trayecto.setIdServicio(idServicio);
        trayecto.setOrden(trayectoRepository.findByIdServicio(idServicio).size() + 1);
        return trayectoRepository.create(trayecto);
    }

    public boolean deleteTrayecto(Integer id) {
        Optional<Trayecto> optionalTrayecto = trayectoRepository.findById(id);
        if (optionalTrayecto.isEmpty()) {
            return false;
        }
        Servicio servicio = buscarServicio(optionalTrayecto.get().getIdServicio());
        Viaje viaje = viajeEditable(servicio.getIdViaje());
        for (SegmentoVuelo segmento : segmentoRepository.findByIdTrayecto(id)) {
            segmentoRepository.delete(segmento.getId());
        }
        trayectoRepository.delete(id);
        motorTareasService.sincronizar(viaje, null);
        return true;
    }

    // --- Segmentos de vuelo ---

    public List<SegmentoVuelo> getSegmentos(Integer idTrayecto) {
        return segmentoRepository.findByIdTrayecto(idTrayecto);
    }

    // Las horas de salida y llegada se escriben en la hora local de cada aeropuerto, como salen en el tiquete.
    public SegmentoVuelo createSegmento(Integer idTrayecto, SegmentoVuelo segmento) {
        Viaje viaje = viajeDelTrayecto(idTrayecto);
        segmento.setId(null);
        segmento.setIdTrayecto(idTrayecto);
        validarSegmento(segmento);
        // Una conexión sale del aeropuerto donde aterrizó el vuelo anterior, y después de que aterrizó.
        List<SegmentoVuelo> anteriores = segmentoRepository.findByIdTrayecto(idTrayecto);
        if (!anteriores.isEmpty()) {
            SegmentoVuelo anterior = anteriores.get(anteriores.size() - 1);
            if (!anterior.getDestino().equals(segmento.getOrigen())) {
                throw new IllegalArgumentException("La conexión debe salir de " + anterior.getDestino()
                        + ", donde termina el vuelo anterior");
            }
            LocalDateTime llegadaAnterior = calculoViajeService.enHoraDeColombia(anterior.getLlegada(), anterior.getDestino());
            LocalDateTime salida = calculoViajeService.enHoraDeColombia(segmento.getSalida(), segmento.getOrigen());
            if (salida.isBefore(llegadaAnterior)) {
                throw new IllegalArgumentException("La conexión sale antes de que llegue el vuelo anterior");
            }
        }
        segmento.setOrden(anteriores.size() + 1);
        SegmentoVuelo guardado = segmentoRepository.create(segmento);
        motorTareasService.sincronizar(viaje, null);
        return guardado;
    }

    // Sirve para cambiar la fecha, la hora o el número de un vuelo ya registrado.
    public Optional<SegmentoVuelo> updateSegmento(Integer id, SegmentoVuelo segmento) {
        Optional<SegmentoVuelo> optionalActual = segmentoRepository.findById(id);
        if (optionalActual.isEmpty()) {
            return Optional.empty();
        }
        SegmentoVuelo actual = optionalActual.get();
        Viaje viaje = viajeDelTrayecto(actual.getIdTrayecto());
        segmento.setId(id);
        segmento.setIdTrayecto(actual.getIdTrayecto());
        segmento.setOrden(actual.getOrden());
        validarSegmento(segmento);
        SegmentoVuelo guardado = segmentoRepository.update(segmento);
        motorTareasService.sincronizar(viaje, null);
        return Optional.of(guardado);
    }

    public boolean deleteSegmento(Integer id) {
        Optional<SegmentoVuelo> optionalSegmento = segmentoRepository.findById(id);
        if (optionalSegmento.isEmpty()) {
            return false;
        }
        Viaje viaje = viajeDelTrayecto(optionalSegmento.get().getIdTrayecto());
        segmentoRepository.delete(id);
        motorTareasService.sincronizar(viaje, null);
        return true;
    }

    // --- Ayudas ---

    private Viaje viajeEditable(Integer idViaje) {
        Optional<Viaje> viaje = viajeRepository.findById(idViaje);
        if (viaje.isEmpty()) {
            throw new IllegalArgumentException("No existe el viaje " + idViaje);
        }
        reglasViajeService.exigirNoCancelado(viaje.get());
        return viaje.get();
    }

    private Servicio buscarServicio(Integer idServicio) {
        Optional<Servicio> servicio = servicioRepository.findById(idServicio);
        if (servicio.isEmpty()) {
            throw new IllegalArgumentException("No existe el servicio " + idServicio);
        }
        return servicio.get();
    }

    private Viaje viajeDelTrayecto(Integer idTrayecto) {
        Optional<Trayecto> trayecto = trayectoRepository.findById(idTrayecto);
        if (trayecto.isEmpty()) {
            throw new IllegalArgumentException("No existe el trayecto " + idTrayecto);
        }
        Servicio servicio = buscarServicio(trayecto.get().getIdServicio());
        return viajeEditable(servicio.getIdViaje());
    }

    private void validar(Servicio servicio) {
        Utilidades.opcion(servicio.getTipo(), "tipo", TIPOS_SERVICIO);
        Utilidades.requerido(servicio.getDescripcion(), "descripcion");
        Utilidades.noNegativo(servicio.getPrecioCliente(), "precioCliente");
        Utilidades.noNegativo(servicio.getCostoCotizado(), "costoCotizado");
        if (servicio.getCostoReal() != null && servicio.getCostoReal() < 0) {
            throw new IllegalArgumentException("El campo costoReal no puede ser negativo");
        }
        if (servicio.getIdProveedor() != null && proveedorRepository.findById(servicio.getIdProveedor()).isEmpty()) {
            throw new IllegalArgumentException("No existe el proveedor " + servicio.getIdProveedor());
        }
        boolean esHotelOTraslado = servicio.getTipo().equals("HOTEL") || servicio.getTipo().equals("TRASLADO");
        if (esHotelOTraslado && servicio.getFechaInicio() == null) {
            throw new IllegalArgumentException("Un hotel o un traslado necesita fechaInicio");
        }
        if (servicio.getFechaInicio() != null && servicio.getFechaFin() != null
                && servicio.getFechaFin().isBefore(servicio.getFechaInicio())) {
            throw new IllegalArgumentException("fechaFin no puede ser anterior a fechaInicio");
        }
    }

    private void validarSegmento(SegmentoVuelo segmento) {
        Utilidades.requerido(segmento.getIdAerolinea(), "idAerolinea");
        Utilidades.requerido(segmento.getNumeroVuelo(), "numeroVuelo");
        Utilidades.requerido(segmento.getOrigen(), "origen");
        Utilidades.requerido(segmento.getDestino(), "destino");
        Utilidades.requerido(segmento.getSalida(), "salida");
        Utilidades.requerido(segmento.getLlegada(), "llegada");
        segmento.setOrigen(segmento.getOrigen().trim().toUpperCase());
        segmento.setDestino(segmento.getDestino().trim().toUpperCase());
        if (aerolineaRepository.findById(segmento.getIdAerolinea()).isEmpty()) {
            throw new IllegalArgumentException("No existe la aerolínea " + segmento.getIdAerolinea());
        }
        if (aeropuertoRepository.findById(segmento.getOrigen()).isEmpty()) {
            throw new IllegalArgumentException("No existe el aeropuerto " + segmento.getOrigen());
        }
        if (aeropuertoRepository.findById(segmento.getDestino()).isEmpty()) {
            throw new IllegalArgumentException("No existe el aeropuerto " + segmento.getDestino());
        }
        // Se comparan en hora de Colombia porque cada aeropuerto puede tener una hora distinta.
        LocalDateTime salida = calculoViajeService.enHoraDeColombia(segmento.getSalida(), segmento.getOrigen());
        LocalDateTime llegada = calculoViajeService.enHoraDeColombia(segmento.getLlegada(), segmento.getDestino());
        if (!llegada.isAfter(salida)) {
            throw new IllegalArgumentException("La llegada debe ser posterior a la salida");
        }
    }
}
