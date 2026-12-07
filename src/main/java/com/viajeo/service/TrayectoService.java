package com.viajeo.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.SegmentoVuelo;
import com.viajeo.models.Servicio;
import com.viajeo.models.Trayecto;
import com.viajeo.models.Viaje;
import com.viajeo.repository.SegmentoVueloRepository;
import com.viajeo.repository.ServicioRepository;
import com.viajeo.repository.TrayectoRepository;

// Trayectos de un vuelo: la ida, el regreso o un tramo suelto.
@Service
public class TrayectoService {
    private static final List<String> TIPOS_TRAYECTO = List.of("IDA", "REGRESO", "TRAMO");

    private final TrayectoRepository trayectoRepository;
    private final ServicioRepository servicioRepository;
    private final SegmentoVueloRepository segmentoRepository;
    private final ReglasViajeService reglasViajeService;
    private final MotorTareasService motorTareasService;

    @Autowired
    public TrayectoService(TrayectoRepository trayectoRepository, ServicioRepository servicioRepository,
            SegmentoVueloRepository segmentoRepository, ReglasViajeService reglasViajeService,
            MotorTareasService motorTareasService) {
        this.trayectoRepository = trayectoRepository;
        this.servicioRepository = servicioRepository;
        this.segmentoRepository = segmentoRepository;
        this.reglasViajeService = reglasViajeService;
        this.motorTareasService = motorTareasService;
    }

    // El trayecto llega con el idServicio (que debe ser de tipo VUELO).
    public Trayecto create(Trayecto trayecto) {
        reglasViajeService.viajeEditableDelServicio(trayecto.getIdServicio());
        Servicio servicio = servicioRepository.findById(trayecto.getIdServicio()).get();
        if (!servicio.getTipo().equals("VUELO")) {
            throw new IllegalArgumentException("Solo los servicios de tipo VUELO tienen trayectos");
        }
        Utilidades.opcion(trayecto.getTipo(), "tipo", TIPOS_TRAYECTO);
        trayecto.setId(null);
        trayecto.setOrden(trayectoRepository.findByIdServicio(trayecto.getIdServicio()).size() + 1);
        return trayectoRepository.create(trayecto);
    }

    public List<Trayecto> getAll() {
        return trayectoRepository.findAll();
    }

    public List<Trayecto> getByServicio(Integer idServicio) {
        return trayectoRepository.findByIdServicio(idServicio);
    }

    public Optional<Trayecto> getById(Integer id) {
        return trayectoRepository.findById(id);
    }

    // Al borrar un trayecto se borran también sus segmentos y se actualizan las tareas del viaje.
    public boolean delete(Integer id) {
        if (trayectoRepository.findById(id).isEmpty()) {
            return false;
        }
        Viaje viaje = reglasViajeService.viajeEditableDelTrayecto(id);
        for (SegmentoVuelo segmento : segmentoRepository.findByIdTrayecto(id)) {
            segmentoRepository.delete(segmento.getId());
        }
        trayectoRepository.delete(id);
        motorTareasService.sincronizar(viaje, null);
        return true;
    }
}
