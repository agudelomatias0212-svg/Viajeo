package com.viajeo.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.Servicio;
import com.viajeo.models.Trayecto;
import com.viajeo.models.Viaje;
import com.viajeo.repository.SegmentoVueloRepository;
import com.viajeo.repository.ServicioRepository;
import com.viajeo.repository.TrayectoRepository;
import com.viajeo.repository.ViajePasajeroRepository;
import com.viajeo.repository.ViajeRepository;

// Reglas de negocio del viaje: qué le falta para poder estar confirmado y cuándo se puede modificar.
@Service
public class ReglasViajeService {
    private final ViajeRepository viajeRepository;
    private final ViajePasajeroRepository viajePasajeroRepository;
    private final ServicioRepository servicioRepository;
    private final TrayectoRepository trayectoRepository;
    private final SegmentoVueloRepository segmentoRepository;
    private final CalculoViajeService calculoViajeService;

    @Autowired
    public ReglasViajeService(ViajeRepository viajeRepository, ViajePasajeroRepository viajePasajeroRepository,
            ServicioRepository servicioRepository, TrayectoRepository trayectoRepository,
            SegmentoVueloRepository segmentoRepository, CalculoViajeService calculoViajeService) {
        this.viajeRepository = viajeRepository;
        this.viajePasajeroRepository = viajePasajeroRepository;
        this.servicioRepository = servicioRepository;
        this.trayectoRepository = trayectoRepository;
        this.segmentoRepository = segmentoRepository;
        this.calculoViajeService = calculoViajeService;
    }

    // Los paquetes y planes turísticos tienen reglas extra: seguro obligatorio y entrega del paquete.
    public boolean llevaPaquete(Viaje viaje) {
        return viaje.getTipoVenta().equals("PAQUETE") || viaje.getTipoVenta().equals("PLAN_TURISTICO");
    }

    // Un viaje cancelado ya no se puede modificar.
    public void exigirNoCancelado(Viaje viaje) {
        if (viaje.getEstado().equals("CANCELADO")) {
            throw new IllegalArgumentException("El viaje está cancelado y no se puede modificar");
        }
    }

    // Busca el viaje y revisa que exista y que no esté cancelado.
    public Viaje viajeEditable(Integer idViaje) {
        if (idViaje == null) {
            throw new IllegalArgumentException("Falta el campo idViaje");
        }
        Optional<Viaje> viaje = viajeRepository.findById(idViaje);
        if (viaje.isEmpty()) {
            throw new IllegalArgumentException("No existe el viaje " + idViaje);
        }
        exigirNoCancelado(viaje.get());
        return viaje.get();
    }

    // El viaje al que pertenece un servicio.
    public Viaje viajeEditableDelServicio(Integer idServicio) {
        if (idServicio == null) {
            throw new IllegalArgumentException("Falta el campo idServicio");
        }
        Optional<Servicio> servicio = servicioRepository.findById(idServicio);
        if (servicio.isEmpty()) {
            throw new IllegalArgumentException("No existe el servicio " + idServicio);
        }
        return viajeEditable(servicio.get().getIdViaje());
    }

    // El viaje al que pertenece un trayecto (trayecto -> servicio -> viaje).
    public Viaje viajeEditableDelTrayecto(Integer idTrayecto) {
        if (idTrayecto == null) {
            throw new IllegalArgumentException("Falta el campo idTrayecto");
        }
        Optional<Trayecto> trayecto = trayectoRepository.findById(idTrayecto);
        if (trayecto.isEmpty()) {
            throw new IllegalArgumentException("No existe el trayecto " + idTrayecto);
        }
        return viajeEditableDelServicio(trayecto.get().getIdServicio());
    }

    // Lista de todo lo que le falta al viaje para confirmarse. Si la lista está vacía, se puede confirmar.
    // vuelosCompletos = true exige que cada vuelo ya tenga sus trayectos y segmentos.
    public List<String> faltantes(Viaje viaje, boolean vuelosCompletos) {
        List<String> faltantes = new ArrayList<>();
        if (viajePasajeroRepository.findByIdViaje(viaje.getId()).isEmpty()) {
            faltantes.add("El viaje no tiene pasajeros");
        }
        List<Servicio> servicios = servicioRepository.findByIdViaje(viaje.getId());
        if (servicios.isEmpty()) {
            faltantes.add("El viaje no tiene servicios");
        }
        boolean tieneSeguro = false;
        for (Servicio servicio : servicios) {
            if (servicio.getTipo().equals("SEGURO")) {
                tieneSeguro = true;
            }
            if (servicio.getTipo().equals("VUELO") && vuelosCompletos) {
                List<Trayecto> trayectos = trayectoRepository.findByIdServicio(servicio.getId());
                if (trayectos.isEmpty()) {
                    faltantes.add("El vuelo \"" + servicio.getDescripcion() + "\" no tiene trayectos");
                }
                for (Trayecto trayecto : trayectos) {
                    if (segmentoRepository.findByIdTrayecto(trayecto.getId()).isEmpty()) {
                        faltantes.add("Un trayecto del vuelo \"" + servicio.getDescripcion() + "\" no tiene segmentos");
                    }
                }
            }
        }
        if (llevaPaquete(viaje) && !tieneSeguro) {
            faltantes.add("Un paquete o plan turístico debe incluir un servicio de seguro");
        }
        if (calculoViajeService.saldo(viaje) > 0 && viaje.getFechaLimitePago() == null) {
            faltantes.add("Hay saldo pendiente: falta la fecha límite de pago");
        }
        return faltantes;
    }
}
