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
import com.viajeo.controller.TableroDto.SaldoPendiente;
import com.viajeo.controller.TableroDto.ViajaHoy;
import com.viajeo.controller.TareaDto.CompletarRequest;
import com.viajeo.controller.TareaDto.TareaRequest;
import com.viajeo.controller.TareaDto.TareaResponse;
import com.viajeo.controller.TareaDto.TareaUpdateRequest;
import com.viajeo.controller.ViajeDto.ViajeItem;
import com.viajeo.models.enums.EstadoTarea;
import com.viajeo.service.TableroService;
import com.viajeo.service.TareaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
@Tag(name = "7. Tareas y tablero", description = "Funcionalidad 2: tareas automáticas y manuales")
public class TareaController {

    private final TareaService tareaService;
    private final TableroService tableroService;
    private final SesionActual sesion;

    public TareaController(TareaService tareaService, TableroService tableroService, SesionActual sesion) {
        this.tareaService = tareaService;
        this.tableroService = tableroService;
        this.sesion = sesion;
    }

    @GetMapping("/tareas")
    @Operation(summary = "Lista compartida de tareas",
            description = "vista = mias | todas (por defecto todas). estado por defecto PENDIENTE. Vencidas primero.")
    public List<TareaResponse> listar(@RequestParam(required = false) String vista,
            @RequestParam(required = false) EstadoTarea estado) {
        return tareaService.listar(vista, estado, sesion.usuarioId());
    }

    @GetMapping("/viajes/{id}/tareas")
    @Operation(summary = "Tareas de un viaje (en cualquier estado)")
    public List<TareaResponse> delViaje(@PathVariable Long id) {
        return tareaService.delViaje(id);
    }

    @GetMapping("/tareas/hoy")
    @Operation(summary = "Mis tareas de hoy y mis vencidas")
    public List<TareaResponse> hoy() {
        return tareaService.hoy(sesion.usuarioId());
    }

    @GetMapping("/tareas/alertas")
    @Operation(summary = "Tareas que vencen en las próximas 24 horas o ya vencidas")
    public List<TareaResponse> alertas() {
        return tareaService.alertas();
    }

    @PostMapping("/tareas")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear una tarea manual", description = "venceEn en hora de Bogotá. Viaje o cliente, no ambos.")
    public TareaResponse crear(@Valid @RequestBody TareaRequest req) {
        return tareaService.crear(req, sesion.usuarioId());
    }

    @PutMapping("/tareas/{id}")
    @Operation(summary = "Editar una tarea", description = "En las automáticas solo cambian responsable y descripción.")
    public TareaResponse actualizar(@PathVariable Long id, @Valid @RequestBody TareaUpdateRequest req) {
        return tareaService.actualizar(id, req);
    }

    @DeleteMapping("/tareas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar una tarea manual")
    public void eliminar(@PathVariable Long id) {
        tareaService.eliminar(id);
    }

    @PatchMapping("/tareas/{id}/completar")
    @Operation(summary = "Completar una tarea", description = "Para 'entregar paquete' exige medioEntrega.")
    public TareaResponse completar(@PathVariable Long id, @RequestBody(required = false) CompletarRequest req) {
        return tareaService.completar(id, req == null ? null : req.medioEntrega(), sesion.usuarioId());
    }

    @GetMapping("/tablero/viajan-hoy")
    @Operation(summary = "Quién viaja hoy (vuelos que salen o llegan hoy)")
    public List<ViajaHoy> viajanHoy() {
        return tableroService.viajanHoy();
    }

    @GetMapping("/tablero/proximos")
    @Operation(summary = "Viajes confirmados que empiezan en los próximos N días")
    public List<ViajeItem> proximos(@RequestParam(defaultValue = "7") int dias) {
        return tableroService.proximos(dias);
    }

    @GetMapping("/tablero/saldos-pendientes")
    @Operation(summary = "Viajes confirmados con saldo por cobrar")
    public List<SaldoPendiente> saldosPendientes() {
        return tableroService.saldosPendientes();
    }
}
