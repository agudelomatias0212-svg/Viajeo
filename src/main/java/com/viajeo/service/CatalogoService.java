package com.viajeo.service;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.viajeo.controller.CatalogoDto.AerolineaRequest;
import com.viajeo.controller.CatalogoDto.AerolineaResponse;
import com.viajeo.controller.CatalogoDto.AeropuertoRequest;
import com.viajeo.controller.CatalogoDto.AeropuertoResponse;
import com.viajeo.controller.CatalogoDto.ProveedorRequest;
import com.viajeo.controller.CatalogoDto.ProveedorResponse;
import com.viajeo.controller.CatalogoDto.ReglaRequest;
import com.viajeo.controller.CatalogoDto.ReglaResponse;
import com.viajeo.models.Aerolinea;
import com.viajeo.models.Aeropuerto;
import com.viajeo.models.Proveedor;
import com.viajeo.models.ReglaTarea;
import com.viajeo.models.enums.TipoTarea;
import com.viajeo.repository.AerolineaRepository;
import com.viajeo.repository.AeropuertoRepository;
import com.viajeo.repository.ProveedorRepository;
import com.viajeo.repository.ReglaTareaRepository;

/** Catálogos: aerolíneas, aeropuertos, proveedores y reglas de tareas. No se eliminan, se desactivan. */
@Service
public class CatalogoService {

    private final AerolineaRepository aerolineaRepo;
    private final AeropuertoRepository aeropuertoRepo;
    private final ProveedorRepository proveedorRepo;
    private final ReglaTareaRepository reglaRepo;

    public CatalogoService(AerolineaRepository aerolineaRepo, AeropuertoRepository aeropuertoRepo,
            ProveedorRepository proveedorRepo, ReglaTareaRepository reglaRepo) {
        this.aerolineaRepo = aerolineaRepo;
        this.aeropuertoRepo = aeropuertoRepo;
        this.proveedorRepo = proveedorRepo;
        this.reglaRepo = reglaRepo;
    }

    // ---------- Aerolíneas ----------

    @Transactional(readOnly = true)
    public List<AerolineaResponse> listarAerolineas() {
        return aerolineaRepo.findAllByOrderByNombreAsc().stream().map(AerolineaResponse::de).toList();
    }

    @Transactional
    public AerolineaResponse crearAerolinea(AerolineaRequest req) {
        Aerolinea aerolinea = new Aerolinea();
        aplicar(aerolinea, req);
        return AerolineaResponse.de(aerolineaRepo.save(aerolinea));
    }

    @Transactional
    public AerolineaResponse actualizarAerolinea(Long id, AerolineaRequest req) {
        Aerolinea aerolinea = aerolineaRepo.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe la aerolínea " + id));
        aplicar(aerolinea, req);
        return AerolineaResponse.de(aerolinea);
    }

    private void aplicar(Aerolinea aerolinea, AerolineaRequest req) {
        String nombre = req.nombre().trim();
        aerolineaRepo.findByNombreIgnoreCase(nombre).ifPresent(otra -> {
            if (!otra.getId().equals(aerolinea.getId())) {
                throw ApiException.conflicto("AEROLINEA_DUPLICADA", "Ya existe una aerolínea con ese nombre");
            }
        });
        String codigo = Textos.limpiar(req.codigoIata());
        if (codigo != null) {
            codigo = codigo.toUpperCase();
            aerolineaRepo.findByCodigoIata(codigo).ifPresent(otra -> {
                if (!otra.getId().equals(aerolinea.getId())) {
                    throw ApiException.conflicto("AEROLINEA_DUPLICADA", "Ya existe una aerolínea con ese código");
                }
            });
        }
        aerolinea.setNombre(nombre);
        aerolinea.setCodigoIata(codigo);
        if (req.horasCheckin() != null) {
            aerolinea.setHorasCheckin(req.horasCheckin());
        } else if (aerolinea.getId() == null) {
            // Aerolínea nueva sin horas: toma el valor por defecto de la regla CHECKIN.
            int porDefecto = reglaRepo.findByTipoTarea(TipoTarea.CHECKIN)
                    .map(r -> Math.abs(r.getDesplazamiento())).filter(h -> h > 0).orElse(24);
            aerolinea.setHorasCheckin(porDefecto);
        }
        if (req.activa() != null) {
            aerolinea.setActiva(req.activa());
        }
    }

    // ---------- Aeropuertos ----------

    @Transactional(readOnly = true)
    public List<AeropuertoResponse> listarAeropuertos() {
        return aeropuertoRepo.findAllByOrderByPaisAscCiudadAsc().stream().map(AeropuertoResponse::de).toList();
    }

    @Transactional
    public AeropuertoResponse crearAeropuerto(AeropuertoRequest req) {
        String codigo = req.codigoIata().toUpperCase();
        if (aeropuertoRepo.existsById(codigo)) {
            throw ApiException.conflicto("AEROPUERTO_DUPLICADO", "Ya existe el aeropuerto " + codigo);
        }
        Aeropuerto aeropuerto = new Aeropuerto();
        aeropuerto.setCodigoIata(codigo);
        aplicar(aeropuerto, req);
        return AeropuertoResponse.de(aeropuertoRepo.save(aeropuerto));
    }

    @Transactional
    public AeropuertoResponse actualizarAeropuerto(String codigo, AeropuertoRequest req) {
        Aeropuerto aeropuerto = aeropuertoRepo.findById(codigo.toUpperCase())
                .orElseThrow(() -> ApiException.noEncontrado("No existe el aeropuerto " + codigo));
        aplicar(aeropuerto, req); // el código no cambia: es la llave
        return AeropuertoResponse.de(aeropuerto);
    }

    private void aplicar(Aeropuerto aeropuerto, AeropuertoRequest req) {
        String zona = req.zonaHoraria().trim();
        try {
            ZoneId.of(zona);
        } catch (DateTimeException e) {
            throw ApiException.solicitudInvalida("ZONA_HORARIA_INVALIDA",
                    "Zona horaria no válida: " + zona + " (ejemplo: America/Bogota)");
        }
        aeropuerto.setNombre(req.nombre().trim());
        aeropuerto.setCiudad(req.ciudad().trim());
        aeropuerto.setPais(req.pais().trim());
        aeropuerto.setZonaHoraria(zona);
    }

    // ---------- Proveedores ----------

    @Transactional(readOnly = true)
    public List<ProveedorResponse> listarProveedores() {
        return proveedorRepo.findAllByOrderByNombreAsc().stream().map(ProveedorResponse::de).toList();
    }

    @Transactional
    public ProveedorResponse crearProveedor(ProveedorRequest req) {
        Proveedor proveedor = new Proveedor();
        aplicar(proveedor, req);
        return ProveedorResponse.de(proveedorRepo.save(proveedor));
    }

    @Transactional
    public ProveedorResponse actualizarProveedor(Long id, ProveedorRequest req) {
        Proveedor proveedor = proveedorRepo.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe el proveedor " + id));
        aplicar(proveedor, req);
        return ProveedorResponse.de(proveedor);
    }

    private void aplicar(Proveedor proveedor, ProveedorRequest req) {
        String nombre = req.nombre().trim();
        proveedorRepo.findByNombreIgnoreCase(nombre).ifPresent(otro -> {
            if (!otro.getId().equals(proveedor.getId())) {
                throw ApiException.conflicto("PROVEEDOR_DUPLICADO", "Ya existe un proveedor con ese nombre");
            }
        });
        proveedor.setNombre(nombre);
        proveedor.setTipo(req.tipo());
        proveedor.setTelefono(Textos.limpiar(req.telefono()));
        proveedor.setEmail(Textos.limpiar(req.email()));
        if (req.activo() != null) {
            proveedor.setActivo(req.activo());
        }
    }

    // ---------- Reglas de tareas ----------

    @Transactional(readOnly = true)
    public List<ReglaResponse> listarReglas() {
        return reglaRepo.findAll().stream().map(ReglaResponse::de).toList();
    }

    /** El cambio aplica a las tareas que se generen o recalculen desde ahora; no reescribe las ya creadas. */
    @Transactional
    public ReglaResponse actualizarRegla(Long id, ReglaRequest req) {
        ReglaTarea regla = reglaRepo.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe la regla " + id));
        regla.setDesplazamiento(req.desplazamiento());
        regla.setUnidad(req.unidad());
        regla.setDescripcion(Textos.limpiar(req.descripcion()));
        regla.setActiva(req.activa());
        return ReglaResponse.de(regla);
    }
}
