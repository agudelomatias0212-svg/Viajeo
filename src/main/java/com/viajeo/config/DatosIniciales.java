package com.viajeo.config;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.viajeo.models.Aerolinea;
import com.viajeo.models.Aeropuerto;
import com.viajeo.models.Proveedor;
import com.viajeo.models.ReglaTarea;
import com.viajeo.models.Usuario;
import com.viajeo.models.enums.Rol;
import com.viajeo.models.enums.TipoProveedor;
import com.viajeo.models.enums.TipoTarea;
import com.viajeo.models.enums.UnidadTiempo;
import com.viajeo.repository.AerolineaRepository;
import com.viajeo.repository.AeropuertoRepository;
import com.viajeo.repository.ProveedorRepository;
import com.viajeo.repository.ReglaTareaRepository;
import com.viajeo.repository.UsuarioRepository;
import com.viajeo.service.ContrasenaService;

/**
 * Carga los datos mínimos al arrancar. Solo inserta lo que falta, así que se puede
 * ejecutar todas las veces sin duplicar nada ni pisar cambios hechos por la agencia.
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);

    private final ReglaTareaRepository reglaRepo;
    private final AeropuertoRepository aeropuertoRepo;
    private final AerolineaRepository aerolineaRepo;
    private final ProveedorRepository proveedorRepo;
    private final UsuarioRepository usuarioRepo;
    private final ContrasenaService contrasenaService;

    @Value("${viajeo.admin.email:}")
    private String adminEmail;
    @Value("${viajeo.admin.password:}")
    private String adminPassword;
    @Value("${viajeo.admin.nombres:Administrador}")
    private String adminNombres;
    @Value("${viajeo.admin.apellidos:Viajeo}")
    private String adminApellidos;

    public DatosIniciales(ReglaTareaRepository reglaRepo, AeropuertoRepository aeropuertoRepo,
            AerolineaRepository aerolineaRepo, ProveedorRepository proveedorRepo,
            UsuarioRepository usuarioRepo, ContrasenaService contrasenaService) {
        this.reglaRepo = reglaRepo;
        this.aeropuertoRepo = aeropuertoRepo;
        this.aerolineaRepo = aerolineaRepo;
        this.proveedorRepo = proveedorRepo;
        this.usuarioRepo = usuarioRepo;
        this.contrasenaService = contrasenaService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        cargarReglas();
        cargarAeropuertos();
        cargarAerolineas();
        cargarProveedores();
        crearAdministradorInicial();
    }

    /** Valores de ejemplo del PDF v2. PENDIENTE: confirmarlos con la agencia. */
    private void cargarReglas() {
        List<ReglaTarea> reglas = List.of(
                new ReglaTarea(TipoTarea.CHECKIN, -48, UnidadTiempo.HORAS,
                        "Hacer check-in. Valor por defecto para aerolíneas nuevas; cada aerolínea tiene sus horas."),
                new ReglaTarea(TipoTarea.CONFIRMAR_LLEGADA, 3, UnidadTiempo.HORAS,
                        "Confirmar con el pasajero que llegó bien, después de la llegada del último vuelo."),
                new ReglaTarea(TipoTarea.CONFIRMAR_HOTEL, -3, UnidadTiempo.DIAS,
                        "Confirmar la reserva con el hotel antes del ingreso."),
                new ReglaTarea(TipoTarea.CONFIRMAR_TRASLADO, -2, UnidadTiempo.DIAS,
                        "Confirmar el traslado con el proveedor."),
                new ReglaTarea(TipoTarea.COBRAR_SALDO, -2, UnidadTiempo.DIAS,
                        "Cobrar el saldo pendiente antes de la fecha límite de pago."),
                new ReglaTarea(TipoTarea.ENTREGAR_PAQUETE, -15, UnidadTiempo.DIAS,
                        "Entregar el paquete (tiquete, seguro, itinerario, vouchers, guías y requisitos)."));
        int nuevas = 0;
        for (ReglaTarea regla : reglas) {
            if (!reglaRepo.existsByTipoTarea(regla.getTipoTarea())) {
                reglaRepo.save(regla);
                nuevas++;
            }
        }
        if (nuevas > 0) {
            log.info("Reglas de tareas creadas: {}", nuevas);
        }
    }

    private void cargarAeropuertos() {
        String bog = "America/Bogota";
        String ny = "America/New_York";
        List<Aeropuerto> aeropuertos = List.of(
                // Colombia
                new Aeropuerto("BOG", "El Dorado", "Bogotá", "Colombia", bog),
                new Aeropuerto("MDE", "José María Córdova", "Medellín", "Colombia", bog),
                new Aeropuerto("CLO", "Alfonso Bonilla Aragón", "Cali", "Colombia", bog),
                new Aeropuerto("CTG", "Rafael Núñez", "Cartagena", "Colombia", bog),
                new Aeropuerto("BAQ", "Ernesto Cortissoz", "Barranquilla", "Colombia", bog),
                new Aeropuerto("SMR", "Simón Bolívar", "Santa Marta", "Colombia", bog),
                new Aeropuerto("ADZ", "Gustavo Rojas Pinilla", "San Andrés", "Colombia", bog),
                new Aeropuerto("PEI", "Matecaña", "Pereira", "Colombia", bog),
                new Aeropuerto("BGA", "Palonegro", "Bucaramanga", "Colombia", bog),
                new Aeropuerto("CUC", "Camilo Daza", "Cúcuta", "Colombia", bog),
                // Internacionales frecuentes
                new Aeropuerto("PTY", "Tocumen", "Ciudad de Panamá", "Panamá", "America/Panama"),
                new Aeropuerto("CUN", "Internacional de Cancún", "Cancún", "México", "America/Cancun"),
                new Aeropuerto("MEX", "Benito Juárez", "Ciudad de México", "México", "America/Mexico_City"),
                new Aeropuerto("PUJ", "Internacional de Punta Cana", "Punta Cana", "República Dominicana", "America/Santo_Domingo"),
                new Aeropuerto("AUA", "Reina Beatrix", "Oranjestad", "Aruba", "America/Aruba"),
                new Aeropuerto("CUR", "Hato", "Willemstad", "Curazao", "America/Curacao"),
                new Aeropuerto("MIA", "Internacional de Miami", "Miami", "Estados Unidos", ny),
                new Aeropuerto("MCO", "Internacional de Orlando", "Orlando", "Estados Unidos", ny),
                new Aeropuerto("JFK", "John F. Kennedy", "Nueva York", "Estados Unidos", ny),
                new Aeropuerto("LIM", "Jorge Chávez", "Lima", "Perú", "America/Lima"),
                new Aeropuerto("MAD", "Adolfo Suárez Madrid-Barajas", "Madrid", "España", "Europe/Madrid"));
        int nuevos = 0;
        for (Aeropuerto a : aeropuertos) {
            if (!aeropuertoRepo.existsById(a.getCodigoIata())) {
                aeropuertoRepo.save(a);
                nuevos++;
            }
        }
        if (nuevos > 0) {
            log.info("Aeropuertos creados: {}", nuevos);
        }
    }

    /** Horas de check-in de referencia. PENDIENTE: verificarlas con la agencia. */
    private void cargarAerolineas() {
        List<Aerolinea> aerolineas = List.of(
                new Aerolinea("Avianca", "AV", 48),
                new Aerolinea("Copa Airlines", "CM", 24),
                new Aerolinea("LATAM", "LA", 48),
                new Aerolinea("Wingo", "P5", 48),
                new Aerolinea("Satena", "9R", 24),
                new Aerolinea("American Airlines", "AA", 24),
                new Aerolinea("Iberia", "IB", 24),
                new Aerolinea("Aeroméxico", "AM", 24));
        int nuevas = 0;
        for (Aerolinea a : aerolineas) {
            if (!aerolineaRepo.existsByNombreIgnoreCase(a.getNombre())) {
                aerolineaRepo.save(a);
                nuevas++;
            }
        }
        if (nuevas > 0) {
            log.info("Aerolíneas creadas: {}", nuevas);
        }
    }

    private void cargarProveedores() {
        List<Proveedor> proveedores = List.of(
                new Proveedor("Bestravel", TipoProveedor.MAYORISTA),
                new Proveedor("Bedsonline", TipoProveedor.HOTELES));
        for (Proveedor p : proveedores) {
            if (!proveedorRepo.existsByNombreIgnoreCase(p.getNombre())) {
                proveedorRepo.save(p);
            }
        }
    }

    /** Crea el primer administrador desde el .env, solo si todavía no hay ninguno. */
    private void crearAdministradorInicial() {
        if (usuarioRepo.existsByRol(Rol.ADMINISTRADOR)) {
            return;
        }
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            log.warn("No hay administrador y ADMIN_EMAIL / ADMIN_PASSWORD están vacíos en el .env: "
                    + "nadie podrá activar cuentas hasta que se configuren.");
            return;
        }
        if (adminPassword.length() < ContrasenaService.LONGITUD_MINIMA) {
            log.warn("ADMIN_PASSWORD debe tener al menos {} caracteres; no se creó el administrador.",
                    ContrasenaService.LONGITUD_MINIMA);
            return;
        }
        String email = adminEmail.trim().toLowerCase();
        if (usuarioRepo.existsByEmail(email)) {
            log.warn("Ya existe un usuario con el email de ADMIN_EMAIL y no es administrador; no se modificó.");
            return;
        }
        Usuario admin = new Usuario();
        admin.setNombres(adminNombres);
        admin.setApellidos(adminApellidos);
        admin.setEmail(email);
        admin.setContrasena(contrasenaService.cifrar(adminPassword));
        admin.setRol(Rol.ADMINISTRADOR);
        admin.setActivo(true);
        usuarioRepo.save(admin);
        log.info("Administrador inicial creado: {}", email);
    }
}
