package com.viajeo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.viajeo.SesionActual;
import com.viajeo.SoloAdmin;
import com.viajeo.controller.AbonoDto.AbonoRequest;
import com.viajeo.controller.AbonoDto.AbonoResponse;
import com.viajeo.controller.AbonoDto.AbonosViaje;
import com.viajeo.controller.ServicioDto.CostoRealRequest;
import com.viajeo.controller.ServicioDto.ServicioRequest;
import com.viajeo.controller.ServicioDto.ServicioResponse;
import com.viajeo.controller.ServicioDto.TrayectoRequest;
import com.viajeo.controller.ServicioDto.TrayectoResponse;
import com.viajeo.controller.ViajeDto.ConfirmacionResponse;
import com.viajeo.controller.ViajeDto.PasajerosRequest;
import com.viajeo.controller.ViajeDto.ViajeDetalle;
import com.viajeo.controller.ViajeDto.ViajeItem;
import com.viajeo.controller.ViajeDto.ViajeRequest;
import com.viajeo.controller.ViajeDto.ViajeUpdateRequest;
import com.viajeo.models.enums.EstadoViaje;
import com.viajeo.service.AbonoService;
import com.viajeo.service.ServicioService;
import com.viajeo.service.ViajeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
@Tag(name = "6. Viajes", description = "Funcionalidad 1: viajes, servicios, vuelos y abonos")
public class ViajeController {

    private final ViajeService viajeService;
    private final ServicioService servicioService;
    private final AbonoService abonoService;
    private final SesionActual sesion;

    public ViajeController(ViajeService viajeService, ServicioService servicioService, AbonoService abonoService,
            SesionActual sesion) {
        this.viajeService = viajeService;
        this.servicioService = servicioService;
        this.abonoService = abonoService;
        this.sesion = sesion;
    }

    // ---------- Viajes ----------

    @PostMapping("/viajes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear viaje (queda COTIZADO)")
    public ViajeDetalle crear(@Valid @RequestBody ViajeRequest req) {
        return viajeService.crear(req, sesion.usuarioId());
    }

    @GetMapping("/viajes")
    @Operation(summary = "Listar viajes", description = "Filtros opcionales por estado, cliente y asesor.")
    public List<ViajeItem> listar(@RequestParam(required = false) EstadoViaje estado,
            @RequestParam(required = false) Long clienteId, @RequestParam(required = false) Long asesorId) {
        return viajeService.listar(estado, clienteId, asesorId);
    }

    @GetMapping("/viajes/{id}")
    @Operation(summary = "Ver un viaje completo con su resumen calculado",
            description = "Total, abonado, saldo, ganancia, fechas y estado mostrado se calculan; no se guardan.")
    public ViajeDetalle obtener(@PathVariable Long id) {
        return viajeService.obtener(id);
    }

    @PutMapping("/viajes/{id}")
    @Operation(summary = "Editar datos generales del viaje")
    public ViajeDetalle actualizar(@PathVariable Long id, @Valid @RequestBody ViajeUpdateRequest req) {
        return viajeService.actualizar(id, req, sesion.usuarioId());
    }

    @PutMapping("/viajes/{id}/pasajeros")
    @Operation(summary = "Reemplazar los pasajeros del viaje")
    public ViajeDetalle pasajeros(@PathVariable Long id, @Valid @RequestBody PasajerosRequest req) {
        return viajeService.reemplazarPasajeros(id, req.pasajeroIds(), sesion.usuarioId());
    }

    @PostMapping("/viajes/{id}/confirmar")
    @Operation(summary = "Confirmar el viaje y generar sus tareas automáticas",
            description = "Si falta algo responde 422 con la lista completa de lo que falta.")
    public ConfirmacionResponse confirmar(@PathVariable Long id) {
        return viajeService.confirmar(id, sesion.usuarioId());
    }

    @PostMapping("/viajes/{id}/cancelar")
    @Operation(summary = "Cancelar el viaje", description = "Cancela sus tareas automáticas pendientes. Los abonos se conservan.")
    public ViajeDetalle cancelar(@PathVariable Long id) {
        return viajeService.cancelar(id, sesion.usuarioId());
    }

    // ---------- Servicios ----------

    @PostMapping("/viajes/{id}/servicios")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Agregar un servicio al viaje",
            description = "HOTEL exige inicio y fin; TRASLADO exige inicio; VUELO no lleva fechas (salen de sus segmentos).")
    public ServicioResponse crearServicio(@PathVariable Long id, @Valid @RequestBody ServicioRequest req) {
        return servicioService.crear(id, req, sesion.usuarioId());
    }

    @PutMapping("/servicios/{id}")
    @Operation(summary = "Editar un servicio")
    public ServicioResponse actualizarServicio(@PathVariable Long id, @Valid @RequestBody ServicioRequest req) {
        return servicioService.actualizar(id, req, sesion.usuarioId());
    }

    @PatchMapping("/servicios/{id}/costo-real")
    @Operation(summary = "Registrar el costo real pagado al proveedor")
    public ServicioResponse costoReal(@PathVariable Long id, @Valid @RequestBody CostoRealRequest req) {
        return servicioService.registrarCostoReal(id, req.costoReal());
    }

    @DeleteMapping("/servicios/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar un servicio con sus trayectos")
    public void eliminarServicio(@PathVariable Long id) {
        servicioService.eliminar(id, sesion.usuarioId());
    }

    // ---------- Trayectos ----------

    @PostMapping("/servicios/{id}/trayectos")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Agregar un trayecto con sus segmentos a un vuelo",
            description = "Horas en hora local de cada aeropuerto, como en el tiquete. Se guardan en UTC.")
    public TrayectoResponse crearTrayecto(@PathVariable Long id, @Valid @RequestBody TrayectoRequest req) {
        return servicioService.crearTrayecto(id, req, sesion.usuarioId());
    }

    @PutMapping("/trayectos/{id}")
    @Operation(summary = "Reemplazar los segmentos de un trayecto")
    public TrayectoResponse actualizarTrayecto(@PathVariable Long id, @Valid @RequestBody TrayectoRequest req) {
        return servicioService.actualizarTrayecto(id, req, sesion.usuarioId());
    }

    @DeleteMapping("/trayectos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar un trayecto")
    public void eliminarTrayecto(@PathVariable Long id) {
        servicioService.eliminarTrayecto(id, sesion.usuarioId());
    }

    // ---------- Abonos ----------

    @PostMapping("/viajes/{id}/abonos")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar un abono", description = "No puede superar el saldo. Si queda en 0, el cobro se completa solo.")
    public AbonoResponse crearAbono(@PathVariable Long id, @Valid @RequestBody AbonoRequest req) {
        return abonoService.crear(id, req, sesion.usuarioId());
    }

    @GetMapping("/viajes/{id}/abonos")
    @Operation(summary = "Listar los abonos del viaje con su saldo")
    public AbonosViaje abonos(@PathVariable Long id) {
        return abonoService.listar(id);
    }

    @DeleteMapping("/abonos/{id}")
    @SoloAdmin
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar un abono para corregir un error (ADMIN)")
    public void eliminarAbono(@PathVariable Long id) {
        abonoService.eliminar(id, sesion.usuarioId());
    }
}
