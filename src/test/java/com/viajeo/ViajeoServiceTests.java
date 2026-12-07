package com.viajeo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.viajeo.models.Cliente;
import com.viajeo.models.Servicio;
import com.viajeo.models.Tarea;
import com.viajeo.models.Usuario;
import com.viajeo.models.Viaje;
import com.viajeo.service.ClienteService;
import com.viajeo.service.ServicioService;
import com.viajeo.service.TareaService;
import com.viajeo.service.UsuarioService;
import com.viajeo.service.ViajeService;

// Pruebas de las reglas del negocio, llamando directamente a los services.
// Corren contra una base H2 en memoria: no tocan la base de datos real.
@SpringBootTest
class ViajeoServiceTests {
    private static final LocalDateTime VUELO = LocalDateTime.of(2027, 3, 10, 8, 0);
    private static final LocalDateTime HOTEL = LocalDateTime.of(2027, 3, 10, 15, 0);
    private static final LocalDateTime TRASLADO = LocalDateTime.of(2027, 3, 10, 10, 0);

    private static int contador = 0;

    @Autowired
    private UsuarioService usuarioService;
    @Autowired
    private ClienteService clienteService;
    @Autowired
    private ViajeService viajeService;
    @Autowired
    private ServicioService servicioService;
    @Autowired
    private TareaService tareaService;

    // ---------- Login y registro ----------

    @Test
    void registroGuardaLaContrasenaEncriptadaYElLoginFunciona() {
        Usuario usuario = nuevoUsuario();
        String email = usuario.getEmail();

        assertNotEquals("clave12345", usuario.getContrasena());
        assertTrue(usuario.getContrasena().startsWith("$2"));
        assertEquals("ASESOR", usuario.getRol());
        assertTrue(usuarioService.login(email, "clave12345").isPresent());
        assertTrue(usuarioService.login(email, "otraClave99").isEmpty());
    }

    @Test
    void noSeRegistranDosUsuariosConElMismoEmail() {
        Usuario usuario = nuevoUsuario();
        Usuario repetido = new Usuario();
        repetido.setNombres("Otro");
        repetido.setApellidos("Usuario");
        repetido.setEmail(usuario.getEmail().toUpperCase());
        repetido.setContrasena("clave12345");

        assertThrows(IllegalArgumentException.class, () -> usuarioService.create(repetido));
    }

    // ---------- Funcionalidad 1: gestión de viajes ----------

    @Test
    void elViajeNaceCotizadoYElResumenSumaLosServicios() {
        Viaje viaje = nuevoViaje("PAQUETE");
        nuevoServicio(viaje.getId(), "VUELO", VUELO, 1200000.0, 1000000.0);
        nuevoServicio(viaje.getId(), "HOTEL", HOTEL, 800000.0, 650000.0);

        Map<String, Object> resumen = viajeService.resumen(viaje.getId());

        assertEquals("COTIZADO", viaje.getEstado());
        assertEquals(2, resumen.get("servicios"));
        assertEquals(2000000.0, resumen.get("total"));
        assertEquals(1650000.0, resumen.get("costo"));
        assertEquals(350000.0, resumen.get("ganancia"));
    }

    @Test
    void noSeConfirmaUnViajeIncompleto() {
        Viaje sinServicios = nuevoViaje("SOLO_TIQUETE");
        assertThrows(IllegalArgumentException.class, () -> viajeService.confirmar(sinServicios.getId()));

        Viaje paqueteSinSeguro = nuevoViaje("PAQUETE");
        nuevoServicio(paqueteSinSeguro.getId(), "VUELO", VUELO, 1200000.0, 1000000.0);
        assertThrows(IllegalArgumentException.class, () -> viajeService.confirmar(paqueteSinSeguro.getId()));

        assertEquals("COTIZADO", viajeService.getById(paqueteSinSeguro.getId()).get().getEstado());
    }

    @Test
    void unPaqueteConfirmadoNoPuedePerderElSeguro() {
        Viaje viaje = nuevoViaje("PAQUETE");
        nuevoServicio(viaje.getId(), "VUELO", VUELO, 1200000.0, 1000000.0);
        Servicio seguro = nuevoServicio(viaje.getId(), "SEGURO", null, 90000.0, 60000.0);
        viajeService.confirmar(viaje.getId());

        assertThrows(IllegalArgumentException.class, () -> servicioService.delete(seguro.getId()));
        assertTrue(servicioService.getById(seguro.getId()).isPresent());
    }

    @Test
    void unViajeCanceladoNoSePuedeModificar() {
        Viaje viaje = nuevoViaje("SOLO_HOTEL");
        viajeService.cancelar(viaje.getId());

        Servicio servicio = new Servicio();
        servicio.setIdViaje(viaje.getId());
        servicio.setTipo("HOTEL");
        servicio.setDescripcion("Hotel Decameron");
        servicio.setFechaInicio(HOTEL);
        servicio.setPrecioCliente(800000.0);
        servicio.setCosto(650000.0);

        assertThrows(IllegalArgumentException.class, () -> servicioService.create(servicio));
        assertThrows(IllegalArgumentException.class, () -> viajeService.cancelar(viaje.getId()));
    }

    // ---------- Funcionalidad 2: tareas automáticas ----------

    @Test
    void unViajeCotizadoNoGeneraTareas() {
        Viaje viaje = nuevoViaje("SOLO_TIQUETE");
        nuevoServicio(viaje.getId(), "VUELO", VUELO, 1200000.0, 1000000.0);

        assertTrue(tareaService.getByViaje(viaje.getId()).isEmpty());
    }

    @Test
    void alConfirmarSeCreanLasTareasConSuFechaDeVencimiento() {
        Viaje viaje = viajeCompleto();

        List<Tarea> creadas = viajeService.confirmar(viaje.getId());

        assertEquals(3, creadas.size()); // el seguro no genera tarea
        assertEquals("CONFIRMADO", viajeService.getById(viaje.getId()).get().getEstado());
        assertEquals(VUELO.minusHours(48), tarea(viaje.getId(), "CHECKIN").getVenceEn());
        assertEquals(HOTEL.minusDays(3), tarea(viaje.getId(), "CONFIRMAR_HOTEL").getVenceEn());
        assertEquals(TRASLADO.minusDays(2), tarea(viaje.getId(), "CONFIRMAR_TRASLADO").getVenceEn());
        assertEquals("PENDIENTE", tarea(viaje.getId(), "CHECKIN").getEstado());
        assertEquals(viaje.getIdAsesor(), tarea(viaje.getId(), "CHECKIN").getIdResponsable());
    }

    @Test
    void lasTareasNoSeDuplican() {
        Viaje viaje = viajeCompleto();
        viajeService.confirmar(viaje.getId());

        // Cada cambio vuelve a revisar las tareas del viaje.
        viaje.setObservaciones("El cliente pide ventana");
        viajeService.update(viaje.getId(), viaje);
        nuevoServicio(viaje.getId(), "OTRO", null, 50000.0, 30000.0);
        assertEquals(3, tareaService.getByViaje(viaje.getId()).size());

        // Un vuelo nuevo en un viaje confirmado sí crea su tarea.
        nuevoServicio(viaje.getId(), "VUELO", VUELO.plusDays(5), 1100000.0, 950000.0);
        assertEquals(4, tareaService.getByViaje(viaje.getId()).size());
    }

    @Test
    void cambiarLaFechaDelServicioMueveLaTareaPendientePeroNoLaCompletada() {
        Viaje viaje = viajeCompleto();
        viajeService.confirmar(viaje.getId());

        Tarea hotel = tarea(viaje.getId(), "CONFIRMAR_HOTEL");
        Tarea datos = new Tarea();
        datos.setCompletadaPor(viaje.getIdAsesor());
        tareaService.completar(hotel.getId(), datos);

        for (Servicio servicio : servicioService.getByViaje(viaje.getId())) {
            if (servicio.getFechaInicio() != null) {
                servicio.setFechaInicio(servicio.getFechaInicio().plusDays(7));
                servicioService.update(servicio.getId(), servicio);
            }
        }

        assertEquals(VUELO.plusDays(7).minusHours(48), tarea(viaje.getId(), "CHECKIN").getVenceEn());
        assertEquals(HOTEL.minusDays(3), tarea(viaje.getId(), "CONFIRMAR_HOTEL").getVenceEn());
        assertEquals("COMPLETADA", tarea(viaje.getId(), "CONFIRMAR_HOTEL").getEstado());
    }

    @Test
    void eliminarUnServicioCancelaSuTarea() {
        Viaje viaje = viajeCompleto();
        viajeService.confirmar(viaje.getId());
        Tarea traslado = tarea(viaje.getId(), "CONFIRMAR_TRASLADO");

        servicioService.delete(traslado.getIdServicio());

        assertEquals("CANCELADA", tarea(viaje.getId(), "CONFIRMAR_TRASLADO").getEstado());
        assertEquals("PENDIENTE", tarea(viaje.getId(), "CHECKIN").getEstado());
    }

    @Test
    void cancelarElViajeCancelaLasTareasPendientes() {
        Viaje viaje = viajeCompleto();
        viajeService.confirmar(viaje.getId());
        Tarea datos = new Tarea();
        datos.setCompletadaPor(viaje.getIdAsesor());
        tareaService.completar(tarea(viaje.getId(), "CHECKIN").getId(), datos);

        viajeService.cancelar(viaje.getId());

        assertEquals("COMPLETADA", tarea(viaje.getId(), "CHECKIN").getEstado());
        assertEquals("CANCELADA", tarea(viaje.getId(), "CONFIRMAR_HOTEL").getEstado());
        assertEquals("CANCELADA", tarea(viaje.getId(), "CONFIRMAR_TRASLADO").getEstado());
    }

    @Test
    void completarUnaTareaGuardaQuienYCuando() {
        Viaje viaje = viajeCompleto();
        viajeService.confirmar(viaje.getId());
        Tarea checkin = tarea(viaje.getId(), "CHECKIN");

        Tarea sinUsuario = new Tarea();
        assertThrows(IllegalArgumentException.class, () -> tareaService.completar(checkin.getId(), sinUsuario));

        Tarea datos = new Tarea();
        datos.setCompletadaPor(viaje.getIdAsesor());
        Tarea completada = tareaService.completar(checkin.getId(), datos).get();

        assertEquals("COMPLETADA", completada.getEstado());
        assertEquals(viaje.getIdAsesor(), completada.getCompletadaPor());
        assertTrue(completada.getCompletadaEn() != null);
        // Una tarea ya completada no se completa dos veces.
        assertThrows(IllegalArgumentException.class, () -> tareaService.completar(checkin.getId(), datos));
    }

    // ---------- Datos de apoyo ----------

    private Usuario nuevoUsuario() {
        contador = contador + 1;
        Usuario usuario = new Usuario();
        usuario.setNombres("Asesor");
        usuario.setApellidos("Prueba");
        usuario.setEmail("asesor" + contador + "@viajeo.test");
        usuario.setContrasena("clave12345");
        return usuarioService.create(usuario);
    }

    private Viaje nuevoViaje(String tipoVenta) {
        contador = contador + 1;
        Cliente cliente = new Cliente();
        cliente.setNombres("Cliente");
        cliente.setApellidos("Prueba");
        cliente.setTelefono("30000" + contador);
        cliente = clienteService.create(cliente);

        Viaje viaje = new Viaje();
        viaje.setIdCliente(cliente.getId());
        viaje.setIdAsesor(nuevoUsuario().getId());
        viaje.setTipoVenta(tipoVenta);
        viaje.setDestino("San Andres");
        return viajeService.create(viaje);
    }

    private Servicio nuevoServicio(Integer idViaje, String tipo, LocalDateTime inicio, Double precio, Double costo) {
        Servicio servicio = new Servicio();
        servicio.setIdViaje(idViaje);
        servicio.setTipo(tipo);
        servicio.setDescripcion("Servicio de prueba " + tipo);
        servicio.setFechaInicio(inicio);
        servicio.setPrecioCliente(precio);
        servicio.setCosto(costo);
        return servicioService.create(servicio);
    }

    // Paquete con vuelo, hotel, traslado y seguro: listo para confirmar.
    private Viaje viajeCompleto() {
        Viaje viaje = nuevoViaje("PAQUETE");
        nuevoServicio(viaje.getId(), "VUELO", VUELO, 1200000.0, 1000000.0);
        nuevoServicio(viaje.getId(), "HOTEL", HOTEL, 800000.0, 650000.0);
        nuevoServicio(viaje.getId(), "TRASLADO", TRASLADO, 120000.0, 80000.0);
        nuevoServicio(viaje.getId(), "SEGURO", null, 90000.0, 60000.0);
        return viaje;
    }

    private Tarea tarea(Integer idViaje, String tipo) {
        for (Tarea tarea : tareaService.getByViaje(idViaje)) {
            if (tarea.getTipo().equals(tipo)) {
                return tarea;
            }
        }
        throw new IllegalStateException("El viaje " + idViaje + " no tiene tarea " + tipo);
    }
}
