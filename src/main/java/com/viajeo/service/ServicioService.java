package com.viajeo.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.SegmentoVuelo;
import com.viajeo.models.Servicio;
import com.viajeo.models.Trayecto;
import com.viajeo.models.Viaje;
import com.viajeo.repository.ProveedorRepository;
import com.viajeo.repository.SegmentoVueloRepository;
import com.viajeo.repository.ServicioRepository;
import com.viajeo.repository.TrayectoRepository;

// Servicios de un viaje: vuelo, hotel, traslado, seguro, actividad u otro.
@Service
public class ServicioService {
    private static final List<String> TIPOS_SERVICIO = List.of("VUELO", "HOTEL", "TRASLADO", "SEGURO", "ACTIVIDAD", "OTRO");

    private final ServicioRepository servicioRepository;
    private final TrayectoRepository trayectoRepository;
    private final SegmentoVueloRepository segmentoRepository;
    private final ProveedorRepository proveedorRepository;
    private final CalculoViajeService calculoViajeService;
    private final ReglasViajeService reglasViajeService;
    private final MotorTareasService motorTareasService;

    @Autowired
    public ServicioService(ServicioRepository servicioRepository, TrayectoRepository trayectoRepository,
            SegmentoVueloRepository segmentoRepository, ProveedorRepository proveedorRepository,
            CalculoViajeService calculoViajeService, ReglasViajeService reglasViajeService,
            MotorTareasService motorTareasService) {
        this.servicioRepository = servicioRepository;
        this.trayectoRepository = trayectoRepository;
        this.segmentoRepository = segmentoRepository;
        this.proveedorRepository = proveedorRepository;
        this.calculoViajeService = calculoViajeService;
        this.reglasViajeService = reglasViajeService;
        this.motorTareasService = motorTareasService;
    }

    // El servicio llega con el idViaje al que pertenece.
    public Servicio create(Servicio servicio) {
        Viaje viaje = reglasViajeService.viajeEditable(servicio.getIdViaje());
        validar(servicio);
        servicio.setId(null);
        Servicio guardado = servicioRepository.create(servicio);
        motorTareasService.sincronizar(viaje, null);
        return guardado;
    }

    public List<Servicio> getAll() {
        return servicioRepository.findAll();
    }

    public List<Servicio> getByViaje(Integer idViaje) {
        return servicioRepository.findByIdViaje(idViaje);
    }

    public Optional<Servicio> getById(Integer id) {
        return servicioRepository.findById(id);
    }

    public Optional<Servicio> update(Integer id, Servicio servicio) {
        Optional<Servicio> optionalActual = servicioRepository.findById(id);
        if (optionalActual.isEmpty()) {
            return Optional.empty();
        }
        Servicio actual = optionalActual.get();
        Viaje viaje = reglasViajeService.viajeEditable(actual.getIdViaje());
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
        Viaje viaje = reglasViajeService.viajeEditable(actual.getIdViaje());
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
}
