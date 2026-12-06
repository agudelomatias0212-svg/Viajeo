package com.viajeo.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.viajeo.exception.ApiException;
import com.viajeo.models.Servicio;
import com.viajeo.models.Tarea;
import com.viajeo.models.Trayecto;
import com.viajeo.models.Usuario;
import com.viajeo.models.Viaje;
import com.viajeo.models.enums.EstadoViaje;
import com.viajeo.models.enums.TipoServicio;
import com.viajeo.models.enums.TipoVenta;

/**
 * Reglas que comparten viajes, servicios, trayectos y abonos:
 * qué le falta a un viaje para estar confirmado y qué pasa después de cada cambio.
 */
@Service
public class ReglasViajeService {

    private final CalculoViajeService calculo;
    private final MotorTareasService motor;

    public ReglasViajeService(CalculoViajeService calculo, MotorTareasService motor) {
        this.calculo = calculo;
        this.motor = motor;
    }

    /** Un viaje cancelado no se modifica ni se reactiva. */
    public void exigirNoCancelado(Viaje viaje) {
        if (viaje.getEstado() == EstadoViaje.CANCELADO) {
            throw ApiException.regla("VIAJE_CANCELADO", "El viaje está cancelado y no se puede modificar");
        }
    }

    public boolean llevaPaquete(Viaje viaje) {
        return viaje.getTipoVenta() == TipoVenta.PAQUETE || viaje.getTipoVenta() == TipoVenta.PLAN_TURISTICO;
    }

    /**
     * Lista de todo lo que le falta al viaje para poder estar confirmado.
     *
     * @param exigirVuelosCompletos false al revisar un viaje ya confirmado, porque un vuelo
     *                              nuevo se crea primero y sus trayectos se agregan después
     */
    public List<String> faltantes(Viaje viaje, boolean exigirVuelosCompletos) {
        List<String> faltantes = new ArrayList<>();
        if (viaje.getPasajeros().isEmpty()) {
            faltantes.add("El viaje no tiene pasajeros");
        }
        if (viaje.getServicios().isEmpty()) {
            faltantes.add("El viaje no tiene servicios");
        }
        boolean tieneSeguro = viaje.getServicios().stream().anyMatch(s -> s.getTipo() == TipoServicio.SEGURO);
        if (llevaPaquete(viaje) && !tieneSeguro) {
            faltantes.add("Un paquete o plan turístico debe incluir un servicio de seguro (RF39)");
        }
        if (exigirVuelosCompletos) {
            for (Servicio s : viaje.getServicios()) {
                if (s.getTipo() != TipoServicio.VUELO) {
                    continue;
                }
                if (s.getTrayectos().isEmpty()) {
                    faltantes.add("El vuelo \"" + s.getDescripcion() + "\" no tiene trayectos");
                }
                for (Trayecto t : s.getTrayectos()) {
                    if (t.getSegmentos().isEmpty()) {
                        faltantes.add("Un trayecto del vuelo \"" + s.getDescripcion() + "\" no tiene segmentos");
                    }
                }
            }
        }
        if (calculo.saldo(viaje).signum() > 0 && viaje.getFechaLimitePago() == null) {
            faltantes.add("Hay saldo pendiente: falta la fecha límite de pago");
        }
        return faltantes;
    }

    /**
     * Se llama después de cualquier cambio en un viaje: verifica que siga siendo
     * consistente y ejecuta el motor de tareas. Si algo falla, la transacción se devuelve.
     */
    public List<Tarea> despuesDeCambiar(Viaje viaje, Usuario actor) {
        BigDecimal saldo = calculo.saldo(viaje);
        if (saldo.signum() < 0) {
            throw ApiException.regla("TOTAL_MENOR_QUE_ABONADO",
                    "Con este cambio el total del viaje quedaría por debajo de lo que el cliente ya abonó ("
                            + CalculoViajeService.pesos(calculo.abonado(viaje)) + ")");
        }
        if (viaje.getEstado() == EstadoViaje.CONFIRMADO) {
            List<String> faltantes = faltantes(viaje, false);
            if (!faltantes.isEmpty()) {
                throw ApiException.regla("VIAJE_CONFIRMADO_INCOMPLETO",
                        "El viaje está confirmado y con este cambio quedaría incompleto", faltantes);
            }
        }
        return motor.sincronizar(viaje, actor);
    }
}
