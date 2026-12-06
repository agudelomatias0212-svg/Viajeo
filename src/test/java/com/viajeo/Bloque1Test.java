package com.viajeo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.viajeo.config.DatosIniciales;
import com.viajeo.models.Cliente;
import com.viajeo.models.Pasajero;
import com.viajeo.models.SegmentoVuelo;
import com.viajeo.models.Servicio;
import com.viajeo.models.Trayecto;
import com.viajeo.models.Usuario;
import com.viajeo.models.Viaje;
import com.viajeo.models.enums.Rol;
import com.viajeo.models.enums.TipoDocumento;
import com.viajeo.models.enums.TipoServicio;
import com.viajeo.models.enums.TipoTrayecto;
import com.viajeo.models.enums.TipoVenta;
import com.viajeo.repository.AbonoRepository;
import com.viajeo.repository.AerolineaRepository;
import com.viajeo.repository.AeropuertoRepository;
import com.viajeo.repository.ClienteRepository;
import com.viajeo.repository.PasajeroRepository;
import com.viajeo.repository.ReglaTareaRepository;
import com.viajeo.repository.UsuarioRepository;
import com.viajeo.repository.ViajeRepository;
import com.viajeo.service.ContrasenaService;

/** Bloque 1: el esquema se crea, los datos iniciales cargan y el cifrado funciona. */
@SpringBootTest
class Bloque1Test {

    @Autowired JdbcTemplate jdbc;
    @Autowired DatosIniciales datosIniciales;
    @Autowired ContrasenaService contrasenaService;
    @Autowired UsuarioRepository usuarioRepo;
    @Autowired ReglaTareaRepository reglaRepo;
    @Autowired AeropuertoRepository aeropuertoRepo;
    @Autowired AerolineaRepository aerolineaRepo;
    @Autowired ClienteRepository clienteRepo;
    @Autowired PasajeroRepository pasajeroRepo;
    @Autowired ViajeRepository viajeRepo;
    @Autowired AbonoRepository abonoRepo;

    @Test
    void creaLas15Tablas() {
        Integer tablas = jdbc.queryForObject("""
                SELECT COUNT(*) FROM information_schema.tables
                WHERE table_schema = 'public' AND table_name IN (
                  'usuarios','clientes','autorizaciones_datos','pasajeros','viajes','viaje_pasajero',
                  'servicios','trayectos','segmentos_vuelo','abonos','reglas_tarea','tareas',
                  'aerolineas','aeropuertos','proveedores')
                """, Integer.class);
        assertThat(tablas).isEqualTo(15);
    }

    @Test
    void cargaDatosInicialesSinDuplicarAlRepetir() {
        long reglas = reglaRepo.count();
        long aeropuertos = aeropuertoRepo.count();
        long aerolineas = aerolineaRepo.count();
        assertThat(reglas).isEqualTo(6);
        assertThat(aeropuertos).isGreaterThan(10);

        datosIniciales.run(); // segunda ejecución, como al reiniciar la aplicación

        assertThat(reglaRepo.count()).isEqualTo(reglas);
        assertThat(aeropuertoRepo.count()).isEqualTo(aeropuertos);
        assertThat(aerolineaRepo.count()).isEqualTo(aerolineas);
        assertThat(usuarioRepo.countByRolAndActivoTrue(Rol.ADMINISTRADOR)).isEqualTo(1);
    }

    @Test
    void creaAdministradorConContrasenaCifrada() {
        Usuario admin = usuarioRepo.findByEmail("admin@viajeo.test").orElseThrow();
        assertThat(admin.getRol()).isEqualTo(Rol.ADMINISTRADOR);
        assertThat(admin.isActivo()).isTrue();
        assertThat(admin.getContrasena()).startsWith("$2").hasSize(60).doesNotContain("clave-de-prueba");
        assertThat(contrasenaService.coincide("clave-de-prueba-123", admin.getContrasena())).isTrue();
        assertThat(contrasenaService.coincide("otra-clave", admin.getContrasena())).isFalse();
    }

    @Test
    void contrasenasLargasNoSeTruncan() {
        // bcrypt solo usa 72 bytes; con el pre-hash SHA-256 dos claves largas distintas no chocan.
        String base = "x".repeat(80);
        String hash = contrasenaService.cifrar(base + "A");
        assertThat(contrasenaService.coincide(base + "B", hash)).isFalse();
    }

    @Test
    @Transactional
    void guardaUnViajeCompletoConVueloYConexion() {
        Usuario asesor = usuarioRepo.findByEmail("admin@viajeo.test").orElseThrow();

        Cliente cliente = new Cliente();
        cliente.setNombres("Ana");
        cliente.setApellidos("Pérez");
        cliente.setTelefono("+573001112233");
        clienteRepo.save(cliente);

        Pasajero pasajero = new Pasajero();
        pasajero.setCliente(cliente);
        pasajero.setNombres("Ana");
        pasajero.setApellidos("Pérez");
        pasajero.setTipoDocumento(TipoDocumento.CC);
        pasajero.setNumeroDocumento("1000000001");
        pasajero.setFechaNacimiento(LocalDate.of(1990, 5, 1));
        pasajeroRepo.save(pasajero);

        Viaje viaje = new Viaje();
        viaje.setCliente(cliente);
        viaje.setAsesor(asesor);
        viaje.setTipoVenta(TipoVenta.PAQUETE);
        viaje.setDestino("Cancún");
        viaje.setPasajeros(Set.of(pasajero));

        Servicio vuelo = new Servicio();
        vuelo.setViaje(viaje);
        vuelo.setTipo(TipoServicio.VUELO);
        vuelo.setDescripcion("Tiquetes BOG-CUN");
        vuelo.setPrecioCliente(new BigDecimal("2500000.00"));
        vuelo.setCostoCotizado(new BigDecimal("2300000.00"));
        viaje.getServicios().add(vuelo);

        Trayecto ida = new Trayecto();
        ida.setServicio(vuelo);
        ida.setTipo(TipoTrayecto.IDA);
        ida.setOrden(1);
        vuelo.getTrayectos().add(ida);

        SegmentoVuelo s1 = segmento(ida, 1, "BOG", "PTY", "2026-12-20T13:00:00Z", "2026-12-20T14:45:00Z");
        SegmentoVuelo s2 = segmento(ida, 2, "PTY", "CUN", "2026-12-20T16:00:00Z", "2026-12-20T18:30:00Z");
        ida.getSegmentos().add(s1);
        ida.getSegmentos().add(s2);

        viajeRepo.saveAndFlush(viaje); // cascada: servicio -> trayecto -> segmentos

        Integer segmentos = jdbc.queryForObject(
                "SELECT COUNT(*) FROM segmentos_vuelo WHERE trayecto_id = ?", Integer.class, ida.getId());
        Integer pasajerosDelViaje = jdbc.queryForObject(
                "SELECT COUNT(*) FROM viaje_pasajero WHERE viaje_id = ?", Integer.class, viaje.getId());
        assertThat(segmentos).isEqualTo(2);
        assertThat(pasajerosDelViaje).isEqualTo(1);
        assertThat(abonoRepo.sumarPorViaje(viaje.getId())).isEqualByComparingTo("0");
        assertThat(clienteRepo.buscar("pér")).extracting(Cliente::getId).containsExactly(cliente.getId());
    }

    @Test
    void noPermiteTelefonoDeClienteRepetido() {
        Cliente a = new Cliente();
        a.setNombres("Luis");
        a.setApellidos("Gómez");
        a.setTelefono("+573009998877");
        clienteRepo.saveAndFlush(a);

        Cliente b = new Cliente();
        b.setNombres("Otro");
        b.setApellidos("Cliente");
        b.setTelefono("+573009998877");
        assertThatThrownBy(() -> clienteRepo.saveAndFlush(b)).isInstanceOf(DataIntegrityViolationException.class);
    }

    private SegmentoVuelo segmento(Trayecto t, int orden, String origen, String destino, String sale, String llega) {
        SegmentoVuelo s = new SegmentoVuelo();
        s.setTrayecto(t);
        s.setOrden(orden);
        s.setAerolinea(aerolineaRepo.findByActivaTrueOrderByNombreAsc().get(0));
        s.setNumeroVuelo("CM" + (100 + orden));
        s.setOrigen(aeropuertoRepo.findById(origen).orElseThrow());
        s.setDestino(aeropuertoRepo.findById(destino).orElseThrow());
        s.setSalidaUtc(Instant.parse(sale));
        s.setLlegadaUtc(Instant.parse(llega));
        return s;
    }
}
