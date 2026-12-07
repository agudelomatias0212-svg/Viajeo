package com.viajeo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.viajeo.models.Abono;
import com.viajeo.models.Aerolinea;
import com.viajeo.models.Cliente;
import com.viajeo.models.Pasajero;
import com.viajeo.models.SegmentoVuelo;
import com.viajeo.models.Servicio;
import com.viajeo.models.Tarea;
import com.viajeo.models.Trayecto;
import com.viajeo.models.Usuario;
import com.viajeo.models.Viaje;
import com.viajeo.models.ViajePasajero;
import com.viajeo.service.AbonoService;
import com.viajeo.service.CalculoViajeService;
import com.viajeo.service.AerolineaService;
import com.viajeo.service.ClienteService;
import com.viajeo.service.DatosInicialesService;
import com.viajeo.service.MotorTareasService;
import com.viajeo.service.PasajeroService;
import com.viajeo.service.SegmentoVueloService;
import com.viajeo.service.ServicioService;
import com.viajeo.service.TareaService;
import com.viajeo.service.TrayectoService;
import com.viajeo.service.UsuarioService;
import com.viajeo.service.Utilidades;
import com.viajeo.service.ViajePasajeroService;
import com.viajeo.service.ViajeService;

// Pruebas de las dos funcionalidades: gestión de viajes y tareas automáticas.
@SpringBootTest
class MotorTareasTest {

    private static int contador = 0;

    @Autowired DatosInicialesService datosIniciales;
    @Autowired UsuarioService usuarioService;
    @Autowired ClienteService clienteService;
    @Autowired PasajeroService pasajeroService;
    @Autowired AerolineaService aerolineaService;
    @Autowired ViajePasajeroService viajePasajeroService;
    @Autowired TrayectoService trayectoService;
    @Autowired SegmentoVueloService segmentoVueloService;
    @Autowired ViajeService viajeService;
    @Autowired ServicioService servicioService;
    @Autowired AbonoService abonoService;
    @Autowired TareaService tareaService;
    @Autowired MotorTareasService motor;
    @Autowired CalculoViajeService calculo;

    Usuario asesor;
    Viaje viaje;
    Servicio hotel;
    Servicio traslado;
    Servicio seguro;
    Trayecto ida;
    Trayecto regreso;
    SegmentoVuelo vueloRegreso;
    LocalDate salida;

    @BeforeEach
    void preparar() {
        datosIniciales.cargar();
    }

    // Caso Cancún: paquete con vuelo de ida con conexión (BOG-PTY-CUN por Copa), regreso directo
    // (CUN-BOG por Avianca), hotel, traslado y seguro. Total $4.800.000.
    private void crearViajeCancun(int diasParaSalir) {
        contador = contador + 1;
        salida = LocalDate.now().plusDays(diasParaSalir);

        Usuario usuario = new Usuario();
        usuario.setNombres("Ema");
        usuario.setApellidos("Castaño");
        usuario.setEmail("asesor" + contador + "@viajeo.test");
        usuario.setContrasena("clave-segura-1");
        asesor = usuarioService.create(usuario);

        Cliente cliente = new Cliente();
        cliente.setNombres("Laura");
        cliente.setApellidos("Gómez");
        cliente.setTelefono("+57300000" + (1000 + contador));
        cliente = clienteService.create(cliente);

        Pasajero pasajero = new Pasajero();
        pasajero.setNombres("Laura");
        pasajero.setApellidos("Gómez");
        pasajero.setTipoDocumento("CC");
        pasajero.setNumeroDocumento("10203040" + contador);
        pasajero.setFechaNacimiento(LocalDate.of(1990, 5, 20));
        pasajero = pasajeroService.create(pasajero);

        Viaje nuevo = new Viaje();
        nuevo.setIdCliente(cliente.getId());
        nuevo.setIdAsesor(asesor.getId());
        nuevo.setTipoVenta("PAQUETE");
        nuevo.setDestino("Cancún");
        nuevo.setCargoAsesoria(300000.0);
        nuevo.setFechaLimitePago(salida.minusDays(20));
        viaje = viajeService.create(nuevo);
        agregarPasajero(viaje.getId(), pasajero.getId());

        Servicio vuelo = servicio("VUELO", "Tiquetes Bogotá - Cancún", 2400000.0, 2000000.0, null, null);
        ida = trayecto(vuelo, "IDA");
        segmento(ida, aerolinea("Copa Airlines"), "CM520", "BOG", "PTY", salida.atTime(6, 0), salida.atTime(7, 30));
        segmento(ida, aerolinea("Copa Airlines"), "CM316", "PTY", "CUN", salida.atTime(9, 0), salida.atTime(11, 30));
        regreso = trayecto(vuelo, "REGRESO");
        vueloRegreso = segmento(regreso, aerolinea("Avianca"), "AV257", "CUN", "BOG",
                salida.plusDays(7).atTime(15, 0), salida.plusDays(7).atTime(18, 0));

        hotel = servicio("HOTEL", "Hotel Riu Cancún", 1800000.0, 1500000.0, salida.atTime(15, 0), salida.plusDays(7).atTime(12, 0));
        traslado = servicio("TRASLADO", "Aeropuerto - hotel", 200000.0, 150000.0, salida.atTime(12, 0), null);
        seguro = servicio("SEGURO", "Asistencia médica", 100000.0, 80000.0, null, null);
    }

    private Servicio servicio(String tipo, String descripcion, Double precio, Double costo, LocalDateTime inicio, LocalDateTime fin) {
        Servicio servicio = new Servicio();
        servicio.setTipo(tipo);
        servicio.setDescripcion(descripcion);
        servicio.setPrecioCliente(precio);
        servicio.setCostoCotizado(costo);
        servicio.setFechaInicio(inicio);
        servicio.setFechaFin(fin);
        servicio.setIdViaje(viaje.getId());
        return servicioService.create(servicio);
    }

    private Trayecto trayecto(Servicio vuelo, String tipo) {
        Trayecto trayecto = new Trayecto();
        trayecto.setTipo(tipo);
        trayecto.setIdServicio(vuelo.getId());
        return trayectoService.create(trayecto);
    }

    private SegmentoVuelo segmento(Trayecto trayecto, Integer idAerolinea, String numero, String origen, String destino,
            LocalDateTime sale, LocalDateTime llega) {
        SegmentoVuelo segmento = new SegmentoVuelo();
        segmento.setIdAerolinea(idAerolinea);
        segmento.setNumeroVuelo(numero);
        segmento.setOrigen(origen);
        segmento.setDestino(destino);
        segmento.setSalida(sale);
        segmento.setLlegada(llega);
        segmento.setIdTrayecto(trayecto.getId());
        return segmentoVueloService.create(segmento);
    }

    private Integer aerolinea(String nombre) {
        for (Aerolinea aerolinea : aerolineaService.getAll()) {
            if (aerolinea.getNombre().equals(nombre)) {
                return aerolinea.getId();
            }
        }
        throw new IllegalStateException("No está la aerolínea " + nombre);
    }

    private void agregarPasajero(Integer idViaje, Integer idPasajero) {
        ViajePasajero viajePasajero = new ViajePasajero();
        viajePasajero.setIdViaje(idViaje);
        viajePasajero.setIdPasajero(idPasajero);
        viajePasajeroService.create(viajePasajero);
    }

    private Abono conViaje(Abono abono) {
        abono.setIdViaje(viaje.getId());
        return abono;
    }

    private List<Tarea> tareas() {
        return tareaService.getByViaje(viaje.getId());
    }

    private Tarea tarea(String clave) {
        for (Tarea tarea : tareas()) {
            if (tarea.getClaveOrigen().equals(clave)) {
                return tarea;
            }
        }
        throw new IllegalStateException("No está la tarea " + clave);
    }

    @Test
    void p01_confirmarCancunCrea8Tareas_unCheckinPorTrayecto_yLlegadaEnElDestinoFinal() {
        crearViajeCancun(60);
        assertThat(tareas()).isEmpty(); // cotizado: todavía no hay tareas

        List<Tarea> creadas = viajeService.confirmar(viaje.getId());

        assertThat(creadas).hasSize(8);
        assertThat(tareas()).extracting(Tarea::getClaveOrigen).containsExactlyInAnyOrder(
                "CHECKIN:TRAYECTO:" + ida.getId(), "CONFIRMAR_LLEGADA:TRAYECTO:" + ida.getId(),
                "CHECKIN:TRAYECTO:" + regreso.getId(), "CONFIRMAR_LLEGADA:TRAYECTO:" + regreso.getId(),
                "CONFIRMAR_HOTEL:SERVICIO:" + hotel.getId(), "CONFIRMAR_TRASLADO:SERVICIO:" + traslado.getId(),
                "COBRAR_SALDO:VIAJE:" + viaje.getId(), "ENTREGAR_PAQUETE:VIAJE:" + viaje.getId());
        // La llegada de la ida es en Cancún (destino final), no en Panamá (escala): 11:30 + 3 horas.
        Tarea llegada = tarea("CONFIRMAR_LLEGADA:TRAYECTO:" + ida.getId());
        assertThat(llegada.getTitulo()).contains("Cancún").contains("Laura Gómez");
        assertThat(llegada.getVenceEn()).isEqualTo(salida.atTime(14, 30));
        assertThat(tarea("CONFIRMAR_HOTEL:SERVICIO:" + hotel.getId()).getVenceEn()).isEqualTo(salida.minusDays(3).atTime(15, 0));
        assertThat(tarea("COBRAR_SALDO:VIAJE:" + viaje.getId()).getVenceEn()).isEqualTo(salida.minusDays(22).atTime(9, 0));
        assertThat(tarea("ENTREGAR_PAQUETE:VIAJE:" + viaje.getId()).getVenceEn()).isEqualTo(salida.minusDays(15).atTime(6, 0));
        assertThat(tareas()).allMatch(t -> t.getOrigen().equals("AUTOMATICA") && t.getIdResponsable().equals(asesor.getId()));
    }

    @Test
    void p02_ejecutarElMotorVariasVecesNoDuplicaTareas() {
        crearViajeCancun(60);
        viajeService.confirmar(viaje.getId());
        Viaje confirmado = viajeService.getById(viaje.getId()).orElseThrow();

        assertThat(motor.sincronizar(confirmado, null)).isEmpty();
        assertThat(motor.sincronizar(confirmado, null)).isEmpty();
        assertThat(tareas()).hasSize(8);
    }

    @Test
    void p03_cambiarLaFechaDelRegresoSoloMueveSusDosTareas() {
        crearViajeCancun(60);
        viajeService.confirmar(viaje.getId());
        LocalDateTime checkinIda = tarea("CHECKIN:TRAYECTO:" + ida.getId()).getVenceEn();
        LocalDateTime hotelAntes = tarea("CONFIRMAR_HOTEL:SERVICIO:" + hotel.getId()).getVenceEn();

        vueloRegreso.setSalida(salida.plusDays(8).atTime(15, 0));
        vueloRegreso.setLlegada(salida.plusDays(8).atTime(18, 0));
        segmentoVueloService.update(vueloRegreso.getId(), vueloRegreso);

        assertThat(tareas()).hasSize(8);
        assertThat(tarea("CHECKIN:TRAYECTO:" + regreso.getId()).getVenceEn()).isEqualTo(salida.plusDays(6).atTime(15, 0));
        assertThat(tarea("CONFIRMAR_LLEGADA:TRAYECTO:" + regreso.getId()).getVenceEn()).isEqualTo(salida.plusDays(8).atTime(21, 0));
        assertThat(tarea("CHECKIN:TRAYECTO:" + ida.getId()).getVenceEn()).isEqualTo(checkinIda);
        assertThat(tarea("CONFIRMAR_HOTEL:SERVICIO:" + hotel.getId()).getVenceEn()).isEqualTo(hotelAntes);
    }

    @Test
    void p04_unaTareaCompletadaNoSeModificaAunqueCambieElServicio() {
        crearViajeCancun(60);
        viajeService.confirmar(viaje.getId());
        Tarea tareaHotel = tarea("CONFIRMAR_HOTEL:SERVICIO:" + hotel.getId());
        LocalDateTime venceAntes = tareaHotel.getVenceEn();
        Tarea datos = new Tarea();
        datos.setCompletadaPor(asesor.getId());
        tareaService.completar(tareaHotel.getId(), datos);

        hotel.setFechaInicio(salida.plusDays(1).atTime(15, 0));
        servicioService.update(hotel.getId(), hotel);

        Tarea despues = tarea("CONFIRMAR_HOTEL:SERVICIO:" + hotel.getId());
        assertThat(despues.getEstado()).isEqualTo("COMPLETADA");
        assertThat(despues.getVenceEn()).isEqualTo(venceAntes);
        assertThat(despues.getCompletadaPor()).isEqualTo(asesor.getId());
    }

    @Test
    void p05_eliminarElTrasladoCancelaSuTarea() {
        crearViajeCancun(60);
        viajeService.confirmar(viaje.getId());

        servicioService.delete(traslado.getId());

        assertThat(tarea("CONFIRMAR_TRASLADO:SERVICIO:" + traslado.getId()).getEstado()).isEqualTo("CANCELADA");
        // Al bajar el total también se actualiza el valor del cobro.
        assertThat(tarea("COBRAR_SALDO:VIAJE:" + viaje.getId()).getTitulo()).contains("$4.600.000");
    }

    @Test
    void p06_unAbonoQueDejaElSaldoEnCeroCompletaElCobro_ySiSeBorraSeReabre() {
        crearViajeCancun(60);
        viajeService.confirmar(viaje.getId());

        Abono abono = new Abono();
        abono.setIdUsuario(asesor.getId());
        abono.setValor(4800000.0);
        abono.setMedioPago("TRANSFERENCIA");
        abono = abonoService.create(conViaje(abono));

        Tarea cobro = tarea("COBRAR_SALDO:VIAJE:" + viaje.getId());
        assertThat(cobro.getEstado()).isEqualTo("COMPLETADA");
        assertThat(cobro.getCompletadaPor()).isEqualTo(asesor.getId());

        // No se puede abonar más de lo que se debe.
        Abono extra = new Abono();
        extra.setIdUsuario(asesor.getId());
        extra.setValor(1000.0);
        extra.setMedioPago("EFECTIVO");
        assertThatThrownBy(() -> abonoService.create(conViaje(extra)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("mayor que el saldo");

        abonoService.delete(abono.getId());
        cobro = tarea("COBRAR_SALDO:VIAJE:" + viaje.getId());
        assertThat(cobro.getEstado()).isEqualTo("PENDIENTE");
        assertThat(cobro.getCompletadaPor()).isNull();
        assertThat(tareas()).hasSize(8);
    }

    @Test
    void p07_cancelarElViajeCancelaLasAutomaticasPendientes() {
        crearViajeCancun(60);
        viajeService.confirmar(viaje.getId());
        Tarea datos = new Tarea();
        datos.setCompletadaPor(asesor.getId());
        tareaService.completar(tarea("CONFIRMAR_HOTEL:SERVICIO:" + hotel.getId()).getId(), datos);

        viajeService.cancelar(viaje.getId());

        assertThat(tarea("CONFIRMAR_HOTEL:SERVICIO:" + hotel.getId()).getEstado()).isEqualTo("COMPLETADA");
        assertThat(tareas()).filteredOn(t -> t.getEstado().equals("CANCELADA")).hasSize(7);
        // Un viaje cancelado ya no se modifica.
        assertThatThrownBy(() -> servicio("OTRO", "Tour", 1000.0, 500.0, null, null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("cancelado");
    }

    @Test
    void p08_soloHotelGeneraConfirmarHotelYCobrarSaldo() {
        crearViajeCancun(60);
        Viaje soloHotel = new Viaje();
        soloHotel.setIdCliente(viaje.getIdCliente());
        soloHotel.setIdAsesor(asesor.getId());
        soloHotel.setTipoVenta("SOLO_HOTEL");
        soloHotel.setDestino("Cartagena");
        soloHotel.setCargoAsesoria(0.0);
        soloHotel.setFechaLimitePago(salida.minusDays(10));
        soloHotel = viajeService.create(soloHotel);
        for (Pasajero pasajero : viajePasajeroService.getPasajeros(viaje.getId())) {
            agregarPasajero(soloHotel.getId(), pasajero.getId());
        }
        viaje = soloHotel;
        Servicio hotelCartagena = servicio("HOTEL", "Hotel Caribe", 900000.0, 700000.0, salida.atTime(15, 0), null);

        List<Tarea> creadas = viajeService.confirmar(soloHotel.getId());

        assertThat(creadas).extracting(Tarea::getClaveOrigen).containsExactlyInAnyOrder(
                "CONFIRMAR_HOTEL:SERVICIO:" + hotelCartagena.getId(), "COBRAR_SALDO:VIAJE:" + soloHotel.getId());
    }

    @Test
    void p09_confirmarUnPaquete5DiasAntesDejaLaEntregaConVencimientoInmediato() {
        crearViajeCancun(5);
        LocalDateTime antes = Utilidades.ahora().minusMinutes(1);

        viajeService.confirmar(viaje.getId());

        // La entrega era 15 días antes: esa fecha ya pasó, así que vence "ahora" y sale como urgente.
        Tarea entrega = tarea("ENTREGAR_PAQUETE:VIAJE:" + viaje.getId());
        assertThat(entrega.getVenceEn()).isAfter(antes).isBefore(Utilidades.ahora().plusMinutes(1));
        // Completarla exige decir cómo se entregó.
        Tarea datos = new Tarea();
        datos.setCompletadaPor(asesor.getId());
        assertThatThrownBy(() -> tareaService.completar(entrega.getId(), datos))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("medioEntrega");
        datos.setMedioEntrega("AMBOS");
        assertThat(tareaService.completar(entrega.getId(), datos).getMedioEntrega()).isEqualTo("AMBOS");
    }

    @Test
    void p10_elCheckinUsaLasHorasDeLaAerolineaDelPrimerVuelo() {
        crearViajeCancun(60);
        viajeService.confirmar(viaje.getId());

        // Ida por Copa: 24 horas antes. Regreso por Avianca: 48 horas antes.
        assertThat(tarea("CHECKIN:TRAYECTO:" + ida.getId()).getVenceEn()).isEqualTo(salida.minusDays(1).atTime(6, 0));
        assertThat(tarea("CHECKIN:TRAYECTO:" + regreso.getId()).getVenceEn()).isEqualTo(salida.plusDays(5).atTime(15, 0));
    }

    @Test
    void confirmarUnViajeIncompletoDiceTodoLoQueFalta() {
        crearViajeCancun(60);
        Viaje vacio = new Viaje();
        vacio.setIdCliente(viaje.getIdCliente());
        vacio.setIdAsesor(asesor.getId());
        vacio.setTipoVenta("PAQUETE");
        vacio.setDestino("San Andrés");
        Viaje guardado = viajeService.create(vacio);
        assertThat(guardado.getEstado()).isEqualTo("COTIZADO");

        assertThatThrownBy(() -> viajeService.confirmar(guardado.getId()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no tiene pasajeros")
                .hasMessageContaining("no tiene servicios")
                .hasMessageContaining("seguro");
    }

    @Test
    void enUnPaqueteConfirmadoNoSePuedeQuitarElSeguroNiLaFechaLimite() {
        crearViajeCancun(60);
        viajeService.confirmar(viaje.getId());

        assertThatThrownBy(() -> servicioService.delete(seguro.getId()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("seguro");

        Viaje cambio = viajeService.getById(viaje.getId()).orElseThrow();
        Viaje sinFecha = new Viaje();
        sinFecha.setTipoVenta(cambio.getTipoVenta());
        sinFecha.setDestino(cambio.getDestino());
        sinFecha.setCargoAsesoria(cambio.getCargoAsesoria());
        sinFecha.setIdCliente(cambio.getIdCliente());
        sinFecha.setIdAsesor(cambio.getIdAsesor());
        sinFecha.setFechaLimitePago(null);
        assertThatThrownBy(() -> viajeService.update(viaje.getId(), sinFecha))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("fecha límite");
        assertThat(viajeService.getById(viaje.getId()).orElseThrow().getFechaLimitePago()).isNotNull();
    }

    @Test
    void losSegmentosDebenSerContinuosYLasHorasSeComparanEnHoraDeColombia() {
        crearViajeCancun(60);
        // La conexión debe salir de donde aterrizó el vuelo anterior (CUN), no de otro aeropuerto.
        assertThatThrownBy(() -> segmento(ida, aerolinea("Avianca"), "AV10", "MIA", "JFK",
                salida.atTime(13, 0), salida.atTime(16, 0)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("CUN");
        // Madrid va 6 horas adelante de Colombia en enero: las 12:00 de allá son las 06:00 de acá.
        assertThat(calculo.enHoraDeColombia(LocalDateTime.of(2027, 1, 15, 12, 0), "MAD"))
                .isEqualTo(LocalDateTime.of(2027, 1, 15, 6, 0));
    }

    @Test
    void elResumenCalculaTotalSaldoYGanancia() {
        crearViajeCancun(60);
        Abono abono = new Abono();
        abono.setIdUsuario(asesor.getId());
        abono.setValor(1000000.0);
        abono.setMedioPago("NEQUI");
        abonoService.create(conViaje(abono));

        Map<String, Object> resumen = viajeService.resumen(viaje.getId());

        assertThat(resumen.get("total")).isEqualTo(4800000.0);
        assertThat(resumen.get("abonado")).isEqualTo(1000000.0);
        assertThat(resumen.get("saldo")).isEqualTo(3800000.0);
        assertThat(resumen.get("ganancia")).isEqualTo(1070000.0);
        assertThat(resumen.get("estadoMostrado")).isEqualTo("COTIZADO");
        assertThat(resumen.get("inicio")).isEqualTo(salida.atTime(6, 0));
        assertThat(resumen.get("fin")).isEqualTo(salida.plusDays(7).atTime(18, 0));
    }
}
