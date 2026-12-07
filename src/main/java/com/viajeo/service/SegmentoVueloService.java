package com.viajeo.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.SegmentoVuelo;
import com.viajeo.models.Viaje;
import com.viajeo.repository.AerolineaRepository;
import com.viajeo.repository.AeropuertoRepository;
import com.viajeo.repository.SegmentoVueloRepository;

// Segmentos de un trayecto: un segmento por cada avión que se toma (un vuelo con escala tiene dos).
@Service
public class SegmentoVueloService {
    private final SegmentoVueloRepository segmentoRepository;
    private final AerolineaRepository aerolineaRepository;
    private final AeropuertoRepository aeropuertoRepository;
    private final CalculoViajeService calculoViajeService;
    private final ReglasViajeService reglasViajeService;
    private final MotorTareasService motorTareasService;

    @Autowired
    public SegmentoVueloService(SegmentoVueloRepository segmentoRepository, AerolineaRepository aerolineaRepository,
            AeropuertoRepository aeropuertoRepository, CalculoViajeService calculoViajeService,
            ReglasViajeService reglasViajeService, MotorTareasService motorTareasService) {
        this.segmentoRepository = segmentoRepository;
        this.aerolineaRepository = aerolineaRepository;
        this.aeropuertoRepository = aeropuertoRepository;
        this.calculoViajeService = calculoViajeService;
        this.reglasViajeService = reglasViajeService;
        this.motorTareasService = motorTareasService;
    }

    // El segmento llega con el idTrayecto. Las horas de salida y llegada se escriben en la hora
    // local de cada aeropuerto, como salen en el tiquete.
    public SegmentoVuelo create(SegmentoVuelo segmento) {
        Viaje viaje = reglasViajeService.viajeEditableDelTrayecto(segmento.getIdTrayecto());
        segmento.setId(null);
        validar(segmento);
        // Una conexión sale del aeropuerto donde aterrizó el vuelo anterior, y después de que aterrizó.
        List<SegmentoVuelo> anteriores = segmentoRepository.findByIdTrayecto(segmento.getIdTrayecto());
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

    public List<SegmentoVuelo> getAll() {
        return segmentoRepository.findAll();
    }

    public List<SegmentoVuelo> getByTrayecto(Integer idTrayecto) {
        return segmentoRepository.findByIdTrayecto(idTrayecto);
    }

    public Optional<SegmentoVuelo> getById(Integer id) {
        return segmentoRepository.findById(id);
    }

    // Sirve para cambiar la fecha, la hora o el número de un vuelo ya registrado.
    public Optional<SegmentoVuelo> update(Integer id, SegmentoVuelo segmento) {
        Optional<SegmentoVuelo> optionalActual = segmentoRepository.findById(id);
        if (optionalActual.isEmpty()) {
            return Optional.empty();
        }
        SegmentoVuelo actual = optionalActual.get();
        Viaje viaje = reglasViajeService.viajeEditableDelTrayecto(actual.getIdTrayecto());
        segmento.setId(id);
        segmento.setIdTrayecto(actual.getIdTrayecto());
        segmento.setOrden(actual.getOrden());
        validar(segmento);
        SegmentoVuelo guardado = segmentoRepository.update(segmento);
        motorTareasService.sincronizar(viaje, null);
        return Optional.of(guardado);
    }

    public boolean delete(Integer id) {
        Optional<SegmentoVuelo> optionalSegmento = segmentoRepository.findById(id);
        if (optionalSegmento.isEmpty()) {
            return false;
        }
        Viaje viaje = reglasViajeService.viajeEditableDelTrayecto(optionalSegmento.get().getIdTrayecto());
        segmentoRepository.delete(id);
        motorTareasService.sincronizar(viaje, null);
        return true;
    }

    private void validar(SegmentoVuelo segmento) {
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
