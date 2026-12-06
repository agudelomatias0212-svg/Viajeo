package com.viajeo.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.viajeo.config.Zonas;
import com.viajeo.dto.AbonoDto.AbonoRequest;
import com.viajeo.dto.AbonoDto.AbonoResponse;
import com.viajeo.dto.AbonoDto.AbonosViaje;
import com.viajeo.exception.ApiException;
import com.viajeo.models.Abono;
import com.viajeo.models.Usuario;
import com.viajeo.models.Viaje;
import com.viajeo.repository.AbonoRepository;

@Service
public class AbonoService {

    private final AbonoRepository abonoRepo;
    private final ViajeService viajeService;
    private final UsuarioService usuarioService;
    private final CalculoViajeService calculo;
    private final ReglasViajeService reglas;
    private final Clock reloj;

    public AbonoService(AbonoRepository abonoRepo, ViajeService viajeService, UsuarioService usuarioService,
            CalculoViajeService calculo, ReglasViajeService reglas, Clock reloj) {
        this.abonoRepo = abonoRepo;
        this.viajeService = viajeService;
        this.usuarioService = usuarioService;
        this.calculo = calculo;
        this.reglas = reglas;
        this.reloj = reloj;
    }

    /**
     * Registra un pago. Se permite en un viaje cotizado (el cliente a veces separa con un pago).
     * Si el saldo queda en 0, el motor completa sola la tarea de cobro.
     */
    @Transactional
    public AbonoResponse crear(Long viajeId, AbonoRequest req, Long usuarioId) {
        Viaje viaje = viajeService.buscar(viajeId);
        reglas.exigirNoCancelado(viaje);
        if (req.fecha().isAfter(LocalDate.now(reloj.withZone(Zonas.BOGOTA)))) {
            throw ApiException.regla("FECHA_FUTURA", "La fecha del abono no puede ser futura");
        }
        BigDecimal saldo = calculo.saldo(viaje);
        if (req.valor().compareTo(saldo) > 0) { // RN8
            throw ApiException.regla("SALDO_EXCEDIDO",
                    "El abono supera el saldo pendiente (" + CalculoViajeService.pesos(saldo) + ")");
        }
        Usuario usuario = usuarioService.buscar(usuarioId);
        Abono abono = new Abono();
        abono.setViaje(viaje);
        abono.setUsuario(usuario);
        abono.setFecha(req.fecha());
        abono.setValor(req.valor());
        abono.setMedioPago(req.medioPago());
        abono.setReferencia(Textos.limpiar(req.referencia()));
        abonoRepo.save(abono);
        reglas.despuesDeCambiar(viaje, usuario);
        return AbonoResponse.de(abono);
    }

    @Transactional(readOnly = true)
    public AbonosViaje listar(Long viajeId) {
        Viaje viaje = viajeService.buscar(viajeId);
        List<AbonoResponse> abonos = abonoRepo.findByViajeIdOrderByFechaAsc(viajeId).stream()
                .map(AbonoResponse::de).toList();
        BigDecimal total = calculo.total(viaje);
        BigDecimal abonado = calculo.abonado(viaje);
        return new AbonosViaje(abonos, total, abonado, total.subtract(abonado));
    }

    /** Solo para corregir errores. Si el viaje confirmado vuelve a tener saldo, el motor reabre el cobro. */
    @Transactional
    public void eliminar(Long id, Long usuarioId) {
        Abono abono = abonoRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("No existe el abono " + id));
        Viaje viaje = abono.getViaje();
        abonoRepo.delete(abono);
        reglas.despuesDeCambiar(viaje, usuarioService.buscar(usuarioId));
    }
}
