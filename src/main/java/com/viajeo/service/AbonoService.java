package com.viajeo.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.Abono;
import com.viajeo.models.Viaje;
import com.viajeo.repository.AbonoRepository;
import com.viajeo.repository.UsuarioRepository;
import com.viajeo.repository.ViajeRepository;

// Pagos del cliente a un viaje. El saldo no se guarda: es el total menos la suma de los abonos.
@Service
public class AbonoService {
    private static final List<String> MEDIOS_PAGO = List.of("EFECTIVO", "TRANSFERENCIA", "TARJETA", "NEQUI", "DAVIPLATA", "OTRO");

    private final AbonoRepository abonoRepository;
    private final ViajeRepository viajeRepository;
    private final UsuarioRepository usuarioRepository;
    private final CalculoViajeService calculoViajeService;
    private final MotorTareasService motorTareasService;

    @Autowired
    public AbonoService(AbonoRepository abonoRepository, ViajeRepository viajeRepository,
            UsuarioRepository usuarioRepository, CalculoViajeService calculoViajeService,
            MotorTareasService motorTareasService) {
        this.abonoRepository = abonoRepository;
        this.viajeRepository = viajeRepository;
        this.usuarioRepository = usuarioRepository;
        this.calculoViajeService = calculoViajeService;
        this.motorTareasService = motorTareasService;
    }

    public List<Abono> getAll() {
        return abonoRepository.findAll();
    }

    public List<Abono> getByViaje(Integer idViaje) {
        return abonoRepository.findByIdViaje(idViaje);
    }

    public Optional<Abono> getById(Integer id) {
        return abonoRepository.findById(id);
    }

    // El abono llega con el idViaje al que se le paga.
    public Abono create(Abono abono) {
        Utilidades.requerido(abono.getIdViaje(), "idViaje");
        Optional<Viaje> optionalViaje = viajeRepository.findById(abono.getIdViaje());
        if (optionalViaje.isEmpty()) {
            throw new IllegalArgumentException("No existe el viaje " + abono.getIdViaje());
        }
        Viaje viaje = optionalViaje.get();
        if (viaje.getEstado().equals("CANCELADO")) {
            throw new IllegalArgumentException("El viaje está cancelado y no recibe abonos");
        }
        Utilidades.requerido(abono.getIdUsuario(), "idUsuario");
        if (usuarioRepository.findById(abono.getIdUsuario()).isEmpty()) {
            throw new IllegalArgumentException("No existe el usuario " + abono.getIdUsuario());
        }
        Utilidades.opcion(abono.getMedioPago(), "medioPago", MEDIOS_PAGO);
        if (abono.getValor() == null || abono.getValor() <= 0) {
            throw new IllegalArgumentException("El valor del abono debe ser mayor que cero");
        }
        double saldo = calculoViajeService.saldo(viaje);
        if (abono.getValor() > saldo) {
            throw new IllegalArgumentException("El abono es mayor que el saldo pendiente (" + Utilidades.pesos(saldo) + ")");
        }
        if (abono.getFecha() == null) {
            abono.setFecha(LocalDate.now());
        }
        abono.setId(null);
        abono.setFechaRegistro(Utilidades.ahora());
        Abono guardado = abonoRepository.create(abono);
        // Si con este abono el saldo queda en cero, la tarea de cobro se completa sola.
        motorTareasService.sincronizar(viaje, abono.getIdUsuario());
        return guardado;
    }

    // Si se borra un abono y vuelve a haber saldo, la tarea de cobro se reabre.
    public boolean delete(Integer id) {
        Optional<Abono> optionalAbono = abonoRepository.findById(id);
        if (optionalAbono.isEmpty()) {
            return false;
        }
        Optional<Viaje> optionalViaje = viajeRepository.findById(optionalAbono.get().getIdViaje());
        abonoRepository.delete(id);
        if (optionalViaje.isPresent()) {
            motorTareasService.sincronizar(optionalViaje.get(), null);
        }
        return true;
    }
}
