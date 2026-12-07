package com.viajeo.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.viajeo.models.Aerolinea;
import com.viajeo.models.Aeropuerto;
import com.viajeo.models.Proveedor;
import com.viajeo.models.ReglaTarea;
import com.viajeo.repository.AerolineaRepository;
import com.viajeo.repository.AeropuertoRepository;
import com.viajeo.repository.ProveedorRepository;
import com.viajeo.repository.ReglaTareaRepository;

// Llena las tablas de apoyo la primera vez que arranca la aplicación (solo si están vacías).
@Service
public class DatosInicialesService {
    private final ReglaTareaRepository reglaTareaRepository;
    private final AeropuertoRepository aeropuertoRepository;
    private final AerolineaRepository aerolineaRepository;
    private final ProveedorRepository proveedorRepository;

    @Autowired
    public DatosInicialesService(ReglaTareaRepository reglaTareaRepository, AeropuertoRepository aeropuertoRepository,
            AerolineaRepository aerolineaRepository, ProveedorRepository proveedorRepository) {
        this.reglaTareaRepository = reglaTareaRepository;
        this.aeropuertoRepository = aeropuertoRepository;
        this.aerolineaRepository = aerolineaRepository;
        this.proveedorRepository = proveedorRepository;
    }

    public void cargar() {
        if (reglaTareaRepository.findAll().isEmpty()) {
            // Desplazamiento negativo = antes del evento; positivo = después.
            regla("CHECKIN", -48, "HORAS", "Hacer check-in. Cada aerolínea tiene sus propias horas.");
            regla("CONFIRMAR_LLEGADA", 3, "HORAS", "Confirmar con el pasajero que llegó bien, después del último vuelo.");
            regla("CONFIRMAR_HOTEL", -3, "DIAS", "Confirmar la reserva con el hotel antes del ingreso.");
            regla("CONFIRMAR_TRASLADO", -2, "DIAS", "Confirmar el traslado con el proveedor.");
            regla("COBRAR_SALDO", -2, "DIAS", "Cobrar el saldo pendiente antes de la fecha límite de pago.");
            regla("ENTREGAR_PAQUETE", -15, "DIAS", "Entregar el paquete (tiquete, seguro, itinerario, vouchers, guías y requisitos).");
        }
        if (aeropuertoRepository.findAll().isEmpty()) {
            String bog = "America/Bogota";
            String ny = "America/New_York";
            aeropuerto("BOG", "El Dorado", "Bogotá", "Colombia", bog);
            aeropuerto("MDE", "José María Córdova", "Medellín", "Colombia", bog);
            aeropuerto("CLO", "Alfonso Bonilla Aragón", "Cali", "Colombia", bog);
            aeropuerto("CTG", "Rafael Núñez", "Cartagena", "Colombia", bog);
            aeropuerto("BAQ", "Ernesto Cortissoz", "Barranquilla", "Colombia", bog);
            aeropuerto("SMR", "Simón Bolívar", "Santa Marta", "Colombia", bog);
            aeropuerto("ADZ", "Gustavo Rojas Pinilla", "San Andrés", "Colombia", bog);
            aeropuerto("PEI", "Matecaña", "Pereira", "Colombia", bog);
            aeropuerto("BGA", "Palonegro", "Bucaramanga", "Colombia", bog);
            aeropuerto("CUC", "Camilo Daza", "Cúcuta", "Colombia", bog);
            aeropuerto("PTY", "Tocumen", "Ciudad de Panamá", "Panamá", "America/Panama");
            aeropuerto("CUN", "Internacional de Cancún", "Cancún", "México", "America/Cancun");
            aeropuerto("MEX", "Benito Juárez", "Ciudad de México", "México", "America/Mexico_City");
            aeropuerto("PUJ", "Internacional de Punta Cana", "Punta Cana", "República Dominicana", "America/Santo_Domingo");
            aeropuerto("AUA", "Reina Beatrix", "Oranjestad", "Aruba", "America/Aruba");
            aeropuerto("CUR", "Hato", "Willemstad", "Curazao", "America/Curacao");
            aeropuerto("MIA", "Internacional de Miami", "Miami", "Estados Unidos", ny);
            aeropuerto("MCO", "Internacional de Orlando", "Orlando", "Estados Unidos", ny);
            aeropuerto("JFK", "John F. Kennedy", "Nueva York", "Estados Unidos", ny);
            aeropuerto("LIM", "Jorge Chávez", "Lima", "Perú", "America/Lima");
            aeropuerto("MAD", "Adolfo Suárez Madrid-Barajas", "Madrid", "España", "Europe/Madrid");
        }
        if (aerolineaRepository.findAll().isEmpty()) {
            aerolinea("Avianca", "AV", 48);
            aerolinea("Copa Airlines", "CM", 24);
            aerolinea("LATAM", "LA", 48);
            aerolinea("Wingo", "P5", 48);
            aerolinea("Satena", "9R", 24);
            aerolinea("American Airlines", "AA", 24);
            aerolinea("Iberia", "IB", 24);
            aerolinea("Aeroméxico", "AM", 24);
        }
        if (proveedorRepository.findAll().isEmpty()) {
            proveedor("Bestravel", "MAYORISTA");
            proveedor("Bedsonline", "HOTELES");
        }
    }

    private void regla(String tipoTarea, int desplazamiento, String unidad, String descripcion) {
        ReglaTarea regla = new ReglaTarea();
        regla.setTipoTarea(tipoTarea);
        regla.setDesplazamiento(desplazamiento);
        regla.setUnidad(unidad);
        regla.setDescripcion(descripcion);
        reglaTareaRepository.create(regla);
    }

    private void aeropuerto(String codigoIata, String nombre, String ciudad, String pais, String zonaHoraria) {
        Aeropuerto aeropuerto = new Aeropuerto();
        aeropuerto.setCodigoIata(codigoIata);
        aeropuerto.setNombre(nombre);
        aeropuerto.setCiudad(ciudad);
        aeropuerto.setPais(pais);
        aeropuerto.setZonaHoraria(zonaHoraria);
        aeropuertoRepository.create(aeropuerto);
    }

    private void aerolinea(String nombre, String codigoIata, int horasCheckin) {
        Aerolinea aerolinea = new Aerolinea();
        aerolinea.setNombre(nombre);
        aerolinea.setCodigoIata(codigoIata);
        aerolinea.setHorasCheckin(horasCheckin);
        aerolineaRepository.create(aerolinea);
    }

    private void proveedor(String nombre, String tipo) {
        Proveedor proveedor = new Proveedor();
        proveedor.setNombre(nombre);
        proveedor.setTipo(tipo);
        proveedorRepository.create(proveedor);
    }
}
