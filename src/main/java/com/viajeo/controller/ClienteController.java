package com.viajeo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.viajeo.SesionActual;
import com.viajeo.controller.ClienteDto.AutorizacionRequest;
import com.viajeo.controller.ClienteDto.AutorizacionResponse;
import com.viajeo.controller.ClienteDto.ClienteRequest;
import com.viajeo.controller.ClienteDto.ClienteResponse;
import com.viajeo.controller.ClienteDto.ClienteUpdateRequest;
import com.viajeo.service.ClienteService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/clientes")
@Tag(name = "4. Clientes", description = "Quien compra y paga los viajes")
public class ClienteController {

    private final ClienteService clienteService;
    private final SesionActual sesion;

    public ClienteController(ClienteService clienteService, SesionActual sesion) {
        this.clienteService = clienteService;
        this.sesion = sesion;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar cliente con su autorización de datos",
            description = "El teléfono se normaliza a +57... y debe ser único. Sin autorización aceptada responde 422.")
    public ClienteResponse crear(@Valid @RequestBody ClienteRequest req) {
        return clienteService.crear(req, sesion.usuarioId());
    }

    @GetMapping
    @Operation(summary = "Buscar clientes", description = "q busca por nombre, apellido o teléfono. Sin q lista todos.")
    public List<ClienteResponse> listar(@RequestParam(required = false) String q) {
        return clienteService.listar(q);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver un cliente con su última autorización")
    public ClienteResponse obtener(@PathVariable Long id) {
        return clienteService.obtener(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar un cliente")
    public ClienteResponse actualizar(@PathVariable Long id, @Valid @RequestBody ClienteUpdateRequest req) {
        return clienteService.actualizar(id, req);
    }

    @PostMapping("/{id}/autorizaciones")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar una nueva autorización de datos")
    public AutorizacionResponse autorizar(@PathVariable Long id, @Valid @RequestBody AutorizacionRequest req) {
        return clienteService.registrarAutorizacion(id, req, sesion.usuarioId());
    }
}
