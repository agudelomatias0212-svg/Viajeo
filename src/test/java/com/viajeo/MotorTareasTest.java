package com.viajeo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

import com.viajeo.controller.AbonoDto.AbonoRequest;
import com.viajeo.controller.ClienteDto.AutorizacionRequest;
import com.viajeo.controller.ClienteDto.ClienteRequest;
import com.viajeo.controller.PasajeroDto.PasajeroRequest;
import com.viajeo.controller.ServicioDto.SegmentoRequest;
import com.viajeo.controller.ServicioDto.ServicioRequest;
import com.viajeo.controller.ServicioDto.TrayectoRequest;
import com.viajeo.controller.TareaDto.TareaResponse;
import com.viajeo.controller.ViajeDto.ViajeDetalle;
import com.viajeo.controller.ViajeDto.ViajeRequest;
import com.viajeo.controller.ViajeDto.ViajeUpdateRequest;
import com.viajeo.service.ApiException;
import com.viajeo.models.enums.CanalAutorizacion;
import com.viajeo.models.enums.EstadoTarea;
import com.viajeo.models.enums.EstadoViaje;
import com.viajeo.models.enums.MedioEntrega;
import com.viajeo.models.enums.MedioPago;
import com.viajeo.models.enums.TipoDocumento;
import com.viajeo.models.enums.TipoServicio;
import com.viajeo.models.enums.TipoTarea;
import com.viajeo.models.enums.TipoTrayecto;
import com.viajeo.models.enums.TipoVenta;
import com.viajeo.repository.AerolineaRepository;
import com.viajeo.repository.UsuarioRepository;
import com.viajeo.repository.ViajeRepository;
import com.viajeo.service.AbonoService;
import com.viajeo.service.ClienteService;
import com.viajeo.service.MotorTareasService;
import com.viajeo.service.PasajeroService;
import com.viajeo.service.ServicioService;
import com.viajeo.service.TareaService;
import com.viajeo.service.ViajeService;

/**
 * Las 10 pruebas obligatorias del motor de tareas (documento de lógica, sección 3.3).
 * Caso base "Cancún": paquete con vuelo ida y regreso con conexión en Panamá, hotel, traslado y seguro.
 */
@SpringBootTest
class MotorTareasTest {

    private static final AtomicInteger CONTADOR = new AtomicInteger(1000);
    private static final BigDecimal TOTAL_CANCUN = new BigDecimal("4380000.00");

    @Autowired ClienteService clienteService;
    @Autowired PasajeroService pasajeroService;
    @Autowired ViajeService viajeService;
    @Autowired ServicioService servicioService;
    @Autowired AbonoService abonoService;
    @Autowired TareaService tareaService;
    @Autowired MotorTareasService motor;
    @Autowired ViajeRepository viajeRepo;
    @Autowired UsuarioRepository usuarioRepo;
    @Autowired AerolineaRepository aerolineaRepo;
    @Autowired TransactionTemplate tx;

    Long adminId;
    Long copa;    // check-in 24 h antes
    Long avianca; // check-in 48 h antes

    /** Ids de lo que se crea en el caso Cancún. */
    record Cancun(Long viajeId, Long vueloId, Long idaId, Long regresoId, Long hotelId, Long trasladoId,
            Long seguroId, LocalDate fecha) {
    }

    @BeforeEach
    void preparar() {
        adminId = usuarioRepo.findByEmail("admin@viajeo.test").orElseThrow().getId();
        copa = aerolineaRepo.findByNombreIgnoreCase("Copa Airlines").orElseThrow().getId();
        avianca = aerolineaRepo.findByNombreIgnoreCase("Avianca").orElseThrow().getId();
    }

    // ---------- 1 ----------
    @Test
    void p01_confirmarCancunCrea8Tareas_unCheckinPorTrayecto_yLlegadaEnElDestinoFinal() {
        Cancun c = crearCancun(60);
        var confirmacion = viajeService.confirmar(c.viajeId(), adminId);

        assertThat(confirmacion.viaje().estado()).isEqualTo(EstadoViaje.CONFIRMADO);
        assertThat(confirmacion.tareasCreadas()).hasSize(8);

        List<TareaResponse> tareas = tareaService.delViaje(c.viajeId());
        assertThat(contarPorTipo(tareas)).containsExactlyInAnyOrderEntriesOf(Map.of(
                TipoTarea.CHECKIN, 2L, TipoTarea.CONFIRMAR_LLEGADA, 2L, TipoTarea.CONFIRMAR_HOTEL, 1L,
                TipoTarea.CONFIRMAR_TRASLADO, 1L, TipoTarea.COBRAR_SALDO, 1L, TipoTarea.ENTREGAR_PAQUETE, 1L));
        // La ida tiene 2 vuelos (BOG-PTY-CUN) pero un solo check-in, y la llegada se confirma en Cancún.
        assertThat(tareas).filteredOn(t -> t.tipo() == TipoTarea.CHECKIN).extracting(TareaResponse::titulo)
                .anyMatch(t -> t.contains("ida") && t.contains("BOG→CUN"));
        assertThat(tareas).filteredOn(t -> t.tipo() == TipoTarea.CONFIRMAR_LLEGADA).extracting(TareaResponse::titulo)
                .anyMatch(t -> t.contains("Cancún")).noneMatch(t -> t.contains("Panamá"));
        assertThat(tareas).allMatch(t -> t.estado() == EstadoTarea.PENDIENTE && t.responsableId().equals(adminId));
    }

    // ---------- 2 ----------
    @Test
    void p02_ejecutarElMotorVariasVecesNoDuplicaTareas() {
        Cancun c = crearCancun(60);
        viajeService.confirmar(c.viajeId(), adminId);
        Map<Long, LocalDateTime> antes = vencimientos(c.viajeId());

        tx.executeWithoutResult(s -> motor.sincronizar(viajeRepo.findById(c.viajeId()).orElseThrow(), null));
        tx.executeWithoutResult(s -> motor.sincronizar(viajeRepo.findById(c.viajeId()).orElseThrow(), null));

        assertThat(vencimientos(c.viajeId())).hasSize(8).isEqualTo(antes);
    }

    // ---------- 3 ----------
    @Test
    void p03_cambiarLaFechaDelRegresoSoloMueveSusDosTareas() {
        Cancun c = crearCancun(60);
        viajeService.confirmar(c.viajeId(), adminId);
        Map<Long, LocalDateTime> antes = vencimientos(c.viajeId());

        servicioService.actualizarTrayecto(c.regresoId(), regreso(c.fecha().plusDays(8)), adminId);

        List<TareaResponse> despues = tareaService.delViaje(c.viajeId());
        assertThat(despues).hasSize(8);
        List<TareaResponse> cambiaron = despues.stream()
                .filter(t -> !t.venceEn().equals(antes.get(t.id()))).toList();
        assertThat(cambiaron).extracting(TareaResponse::tipo)
                .containsExactlyInAnyOrder(TipoTarea.CHECKIN, TipoTarea.CONFIRMAR_LLEGADA);
        assertThat(cambiaron).allMatch(t -> t.titulo().contains("regreso"));
        assertThat(cambiaron).allMatch(t -> t.venceEn().equals(antes.get(t.id()).plusDays(1)));
    }

    // ---------- 4 ----------
    @Test
    void p04_unaTareaCompletadaNoSeModificaAunqueCambieElVuelo() {
        Cancun c = crearCancun(60);
        viajeService.confirmar(c.viajeId(), adminId);
        TareaResponse checkinIda = tareaService.delViaje(c.viajeId()).stream()
                .filter(t -> t.tipo() == TipoTarea.CHECKIN && t.titulo().contains("ida")).findFirst().orElseThrow();
        tareaService.completar(checkinIda.id(), null, adminId);

        servicioService.actualizarTrayecto(c.idaId(), ida(c.fecha().minusDays(1)), adminId);

        TareaResponse igual = tareaService.delViaje(c.viajeId()).stream()
                .filter(t -> t.id().equals(checkinIda.id())).findFirst().orElseThrow();
        assertThat(igual.estado()).isEqualTo(EstadoTarea.COMPLETADA);
        assertThat(igual.venceEn()).isEqualTo(checkinIda.venceEn());
        assertThat(igual.completadaPor()).isNotNull();
        assertThat(tareaService.delViaje(c.viajeId())).hasSize(8);
    }

    // ---------- 5 ----------
    @Test
    void p05_eliminarElTrasladoCancelaSuTarea() {
        Cancun c = crearCancun(60);
        viajeService.confirmar(c.viajeId(), adminId);

        servicioService.eliminar(c.trasladoId(), adminId);

        List<TareaResponse> tareas = tareaService.delViaje(c.viajeId());
        assertThat(tareas).filteredOn(t -> t.tipo() == TipoTarea.CONFIRMAR_TRASLADO)
                .singleElement().matches(t -> t.estado() == EstadoTarea.CANCELADA);
        assertThat(tareas).filteredOn(t -> t.estado() == EstadoTarea.PENDIENTE).hasSize(7);
    }

    // ---------- 6 ----------
    @Test
    void p06_unAbonoQueDejaElSaldoEnCeroCompletaElCobro_ySiSeBorraSeReabre() {
        Cancun c = crearCancun(60);
        viajeService.confirmar(c.viajeId(), adminId);
        LocalDate hoy = LocalDate.now(Zonas.BOGOTA);

        // RN8: un abono no puede superar el saldo.
        assertThatThrownBy(() -> abonoService.crear(c.viajeId(),
                new AbonoRequest(hoy, TOTAL_CANCUN.add(BigDecimal.ONE), MedioPago.TRANSFERENCIA, null), adminId))
                .isInstanceOf(ApiException.class).hasMessageContaining("supera el saldo");

        abonoService.crear(c.viajeId(), new AbonoRequest(hoy, new BigDecimal("1000000"), MedioPago.NEQUI, "A1"), adminId);
        assertThat(cobro(c.viajeId()).estado()).isEqualTo(EstadoTarea.PENDIENTE);
        assertThat(cobro(c.viajeId()).titulo()).contains("$3.380.000");

        var ultimo = abonoService.crear(c.viajeId(),
                new AbonoRequest(hoy, new BigDecimal("3380000"), MedioPago.TRANSFERENCIA, "A2"), adminId);
        assertThat(cobro(c.viajeId()).estado()).isEqualTo(EstadoTarea.COMPLETADA);
        assertThat(cobro(c.viajeId()).completadaPor()).isNotNull();
        assertThat(viajeService.obtener(c.viajeId()).resumen().saldo()).isEqualByComparingTo("0");

        abonoService.eliminar(ultimo.id(), adminId); // corrección: el viaje vuelve a tener saldo
        assertThat(cobro(c.viajeId()).estado()).isEqualTo(EstadoTarea.PENDIENTE);
        assertThat(tareaService.delViaje(c.viajeId())).hasSize(8);
    }

    // ---------- 7 ----------
    @Test
    void p07_cancelarElViajeCancelaLasAutomaticasPendientes() {
        Cancun c = crearCancun(60);
        viajeService.confirmar(c.viajeId(), adminId);
        TareaResponse hotel = tareaService.delViaje(c.viajeId()).stream()
                .filter(t -> t.tipo() == TipoTarea.CONFIRMAR_HOTEL).findFirst().orElseThrow();
        tareaService.completar(hotel.id(), null, adminId);

        ViajeDetalle cancelado = viajeService.cancelar(c.viajeId(), adminId);

        assertThat(cancelado.estado()).isEqualTo(EstadoViaje.CANCELADO);
        List<TareaResponse> tareas = tareaService.delViaje(c.viajeId());
        assertThat(tareas).filteredOn(t -> t.estado() == EstadoTarea.CANCELADA).hasSize(7);
        assertThat(tareas).filteredOn(t -> t.estado() == EstadoTarea.COMPLETADA).hasSize(1); // la ya hecha se conserva
        // Un viaje cancelado no se modifica ni se reactiva.
        assertThatThrownBy(() -> viajeService.confirmar(c.viajeId(), adminId)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> servicioService.eliminar(c.hotelId(), adminId)).isInstanceOf(ApiException.class);
    }

    // ---------- 8 ----------
    @Test
    void p08_soloHotelGeneraConfirmarHotelYCobrarSaldo() {
        LocalDate fecha = LocalDate.now(Zonas.BOGOTA).plusDays(40);
        Long viajeId = crearViaje(TipoVenta.SOLO_HOTEL, "Cartagena", fecha.minusDays(10));
        servicioService.crear(viajeId, new ServicioRequest(TipoServicio.HOTEL, "Hotel Caribe 3 noches", "H-100", null,
                fecha.atTime(15, 0), fecha.plusDays(3).atTime(11, 0),
                new BigDecimal("900000"), new BigDecimal("780000"), null), adminId);

        viajeService.confirmar(viajeId, adminId);

        assertThat(tareaService.delViaje(viajeId)).extracting(TareaResponse::tipo)
                .containsExactlyInAnyOrder(TipoTarea.CONFIRMAR_HOTEL, TipoTarea.COBRAR_SALDO);
        assertThat(viajeService.obtener(viajeId).resumen().soloIda()).isFalse();
    }

    // ---------- 9 ----------
    @Test
    void p09_confirmarUnPaquete5DiasAntesDejaLaEntregaConVencimientoInmediato() {
        Cancun c = crearCancun(5);
        LocalDateTime antes = LocalDateTime.now(Zonas.BOGOTA).minusSeconds(2);
        viajeService.confirmar(c.viajeId(), adminId);
        LocalDateTime despues = LocalDateTime.now(Zonas.BOGOTA).plusSeconds(2);

        TareaResponse entrega = tareaService.delViaje(c.viajeId()).stream()
                .filter(t -> t.tipo() == TipoTarea.ENTREGAR_PAQUETE).findFirst().orElseThrow();
        // La regla dice 15 días antes; como ya pasó, vence "ahora" para que aparezca como urgente.
        assertThat(entrega.venceEn()).isBetween(antes, despues);
        assertThat(tareaService.alertas()).extracting(TareaResponse::id).contains(entrega.id());

        // Completar la entrega exige decir cómo se entregó.
        assertThatThrownBy(() -> tareaService.completar(entrega.id(), null, adminId))
                .isInstanceOf(ApiException.class).hasMessageContaining("FISICO");
        assertThat(tareaService.completar(entrega.id(), MedioEntrega.AMBOS, adminId).medioEntrega())
                .isEqualTo(MedioEntrega.AMBOS);
    }

    // ---------- 10 ----------
    @Test
    void p10_elCheckinUsaLasHorasDeLaAerolineaDelPrimerVuelo() {
        Cancun c = crearCancun(60);
        viajeService.confirmar(c.viajeId(), adminId);
        List<TareaResponse> checkins = tareaService.delViaje(c.viajeId()).stream()
                .filter(t -> t.tipo() == TipoTarea.CHECKIN).toList();

        // Ida: primer vuelo en Copa (24 h). Sale 08:00 hora de Bogotá.
        assertThat(checkins).filteredOn(t -> t.titulo().contains("ida")).singleElement()
                .matches(t -> t.venceEn().equals(c.fecha().atTime(8, 0).minusHours(24)));
        // Regreso: primer vuelo en Avianca (48 h). Sale 14:00 de Cancún, misma hora que Bogotá.
        assertThat(checkins).filteredOn(t -> t.titulo().contains("regreso")).singleElement()
                .matches(t -> t.venceEn().equals(c.fecha().plusDays(7).atTime(14, 0).minusHours(48)));
    }

    // ---------- Reglas alrededor del motor ----------

    @Test
    void confirmarUnViajeIncompletoListaTodoLoQueFalta() {
        Long viajeId = crearViaje(TipoVenta.PAQUETE, "San Andrés", null);
        Long vuelo = servicioService.crear(viajeId, new ServicioRequest(TipoServicio.VUELO, "Tiquetes", null, null,
                null, null, new BigDecimal("800000"), new BigDecimal("700000"), null), adminId).id();
        assertThat(vuelo).isNotNull();

        assertThatThrownBy(() -> viajeService.confirmar(viajeId, adminId))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getCodigo()).isEqualTo("VIAJE_INCOMPLETO");
                    assertThat(e.getDetalles()).hasSize(3); // sin seguro, vuelo sin trayectos, saldo sin fecha límite
                });
        assertThat(tareaService.delViaje(viajeId)).isEmpty(); // un viaje cotizado no genera tareas
    }

    @Test
    void enUnPaqueteConfirmadoNoSePuedeQuitarElSeguroNiLaFechaLimite() {
        Cancun c = crearCancun(60);
        viajeService.confirmar(c.viajeId(), adminId);

        assertThatThrownBy(() -> servicioService.eliminar(c.seguroId(), adminId))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getCodigo()).isEqualTo("VIAJE_CONFIRMADO_INCOMPLETO"));
        assertThatThrownBy(() -> viajeService.actualizar(c.viajeId(), new ViajeUpdateRequest(TipoVenta.PAQUETE,
                "Cancún", null, new BigDecimal("200000"), null, null, null), adminId))
                .isInstanceOf(ApiException.class);
        // Nada cambió: la transacción se devolvió completa.
        assertThat(viajeService.obtener(c.viajeId()).servicios()).hasSize(4);
        assertThat(tareaService.delViaje(c.viajeId())).filteredOn(t -> t.estado() == EstadoTarea.PENDIENTE).hasSize(8);
    }

    @Test
    void losSegmentosDebenSerContinuosYLasHorasSeGuardanEnUtc() {
        Cancun c = crearCancun(60);
        // Conexión rota: el segundo vuelo sale de Madrid, no de Panamá, y antes de que llegue el primero.
        TrayectoRequest roto = new TrayectoRequest(TipoTrayecto.TRAMO, null, List.of(
                new SegmentoRequest(copa, "CM100", "BOG", "PTY", c.fecha().atTime(8, 0), c.fecha().atTime(9, 45)),
                new SegmentoRequest(copa, "CM200", "MAD", "CUN", c.fecha().atTime(9, 0), c.fecha().atTime(13, 30))));
        assertThatThrownBy(() -> servicioService.crearTrayecto(c.vueloId(), roto, adminId))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getDetalles()).hasSize(2));
        // Ya hay una IDA en el viaje: no se permite otra.
        assertThatThrownBy(() -> servicioService.crearTrayecto(c.vueloId(), ida(c.fecha()), adminId))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCodigo()).isEqualTo("TRAYECTO_REPETIDO"));

        // BOG 22:00 -> MAD 14:00 del día siguiente: en hora local parece que dura 16 h; en UTC son 10 h.
        var tramo = servicioService.crearTrayecto(c.vueloId(), new TrayectoRequest(TipoTrayecto.TRAMO, null, List.of(
                new SegmentoRequest(avianca, "av10", "bog", "mad", c.fecha().plusDays(20).atTime(22, 0),
                        c.fecha().plusDays(21).atTime(14, 0)))), adminId);
        var segmento = tramo.segmentos().get(0);
        assertThat(java.time.Duration.between(segmento.salidaUtc(), segmento.llegadaUtc()).toHours())
                .isBetween(9L, 10L); // 10 h en invierno europeo, 9 h en verano
        assertThat(segmento.salidaLocal()).isEqualTo(c.fecha().plusDays(20).atTime(22, 0));
        assertThat(segmento.llegadaLocal()).isEqualTo(c.fecha().plusDays(21).atTime(14, 0));
        assertThat(segmento.numeroVuelo()).isEqualTo("AV10");
    }

    @Test
    void elResumenCalculaTotalSaldoYGanancia() {
        Cancun c = crearCancun(60);
        var resumen = viajeService.obtener(c.viajeId()).resumen();
        assertThat(resumen.total()).isEqualByComparingTo(TOTAL_CANCUN);
        assertThat(resumen.saldo()).isEqualByComparingTo(TOTAL_CANCUN);
        // 200.000 de asesoría + (2.500.000-2.300.000) + (1.500.000-1.300.000) + (100.000-80.000) + (80.000-60.000)
        assertThat(resumen.ganancia()).isEqualByComparingTo("640000");
        assertThat(resumen.gananciaReal()).isFalse();
        assertThat(resumen.estadoMostrado()).isEqualTo("COTIZADO");
        assertThat(resumen.fechaInicio()).isEqualTo(c.fecha().atTime(8, 0));
        assertThat(resumen.soloIda()).isFalse();
        assertThat(resumen.alertas()).isEmpty();

        // El hotel terminó costando más de lo que se cobró: la ganancia baja y aparece la alerta (RN7).
        servicioService.registrarCostoReal(c.hotelId(), new BigDecimal("1600000"));
        var conPerdida = viajeService.obtener(c.viajeId()).resumen();
        assertThat(conPerdida.ganancia()).isEqualByComparingTo("340000");
        assertThat(conPerdida.alertas()).singleElement().asString().contains("Hotel");
    }

    // ---------- Apoyo ----------

    private Cancun crearCancun(int diasHastaElViaje) {
        LocalDate fecha = LocalDate.now(Zonas.BOGOTA).plusDays(diasHastaElViaje);
        Long viajeId = crearViaje(TipoVenta.PAQUETE, "Cancún", LocalDate.now(Zonas.BOGOTA).plusDays(diasHastaElViaje / 2));

        Long vuelo = servicioService.crear(viajeId, new ServicioRequest(TipoServicio.VUELO, "Tiquetes BOG-CUN-BOG",
                "ABC123", null, null, null, new BigDecimal("2500000"), new BigDecimal("2300000"), null), adminId).id();
        Long idaId = servicioService.crearTrayecto(vuelo, ida(fecha), adminId).id();
        Long regresoId = servicioService.crearTrayecto(vuelo, regreso(fecha.plusDays(7)), adminId).id();
        Long hotel = servicioService.crear(viajeId, new ServicioRequest(TipoServicio.HOTEL, "Hotel Riu Cancún 7 noches",
                "H-777", null, fecha.atTime(15, 0), fecha.plusDays(7).atTime(11, 0),
                new BigDecimal("1500000"), new BigDecimal("1300000"), null), adminId).id();
        Long traslado = servicioService.crear(viajeId, new ServicioRequest(TipoServicio.TRASLADO,
                "Traslado aeropuerto - hotel", null, null, fecha.atTime(14, 0), null,
                new BigDecimal("100000"), new BigDecimal("80000"), null), adminId).id();
        Long seguro = servicioService.crear(viajeId, new ServicioRequest(TipoServicio.SEGURO, "Asistencia médica",
                null, null, null, null, new BigDecimal("80000"), new BigDecimal("60000"), null), adminId).id();
        return new Cancun(viajeId, vuelo, idaId, regresoId, hotel, traslado, seguro, fecha);
    }

    /** Ida con conexión: BOG 08:00 -> PTY 09:45 (Copa), PTY 11:00 -> CUN 13:30. */
    private TrayectoRequest ida(LocalDate dia) {
        return new TrayectoRequest(TipoTrayecto.IDA, 1, List.of(
                new SegmentoRequest(copa, "CM254", "BOG", "PTY", dia.atTime(8, 0), dia.atTime(9, 45)),
                new SegmentoRequest(copa, "CM316", "PTY", "CUN", dia.atTime(11, 0), dia.atTime(13, 30))));
    }

    /** Regreso con conexión: CUN 14:00 -> PTY 16:30 (Avianca), PTY 18:00 -> BOG 19:40. */
    private TrayectoRequest regreso(LocalDate dia) {
        return new TrayectoRequest(TipoTrayecto.REGRESO, 2, List.of(
                new SegmentoRequest(avianca, "AV317", "CUN", "PTY", dia.atTime(14, 0), dia.atTime(16, 30)),
                new SegmentoRequest(copa, "CM255", "PTY", "BOG", dia.atTime(18, 0), dia.atTime(19, 40))));
    }

    private Long crearViaje(TipoVenta tipo, String destino, LocalDate fechaLimitePago) {
        int n = CONTADOR.incrementAndGet();
        Long clienteId = clienteService.crear(new ClienteRequest("Ana " + n, "Pérez", "300 555 " + n, null,
                "Luis Pérez", "3105550000", null,
                new AutorizacionRequest(true, CanalAutorizacion.WHATSAPP, "v1")), adminId).id();
        Long pasajeroId = pasajeroService.crear(new PasajeroRequest(clienteId, "Ana " + n, "Pérez", TipoDocumento.CC,
                "10" + n, LocalDate.of(1990, 5, 1), null, null, null)).id();
        return viajeService.crear(new ViajeRequest(clienteId, List.of(pasajeroId), tipo, destino, fechaLimitePago,
                new BigDecimal("200000"), null, null, null), adminId).id();
    }

    private Map<Long, LocalDateTime> vencimientos(Long viajeId) {
        return tareaService.delViaje(viajeId).stream()
                .collect(Collectors.toMap(TareaResponse::id, TareaResponse::venceEn));
    }

    private Map<TipoTarea, Long> contarPorTipo(List<TareaResponse> tareas) {
        return tareas.stream().collect(Collectors.groupingBy(TareaResponse::tipo, Collectors.counting()));
    }

    private TareaResponse cobro(Long viajeId) {
        return tareaService.delViaje(viajeId).stream()
                .filter(t -> t.tipo() == TipoTarea.COBRAR_SALDO).findFirst().orElseThrow();
    }
}
