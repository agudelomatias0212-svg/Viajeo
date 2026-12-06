package com.viajeo.service;

import java.time.Clock;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.viajeo.dto.ClienteDto.AutorizacionRequest;
import com.viajeo.dto.ClienteDto.AutorizacionResponse;
import com.viajeo.dto.ClienteDto.ClienteRequest;
import com.viajeo.dto.ClienteDto.ClienteResponse;
import com.viajeo.dto.ClienteDto.ClienteUpdateRequest;
import com.viajeo.exception.ApiException;
import com.viajeo.models.AutorizacionDatos;
import com.viajeo.models.Cliente;
import com.viajeo.repository.AutorizacionDatosRepository;
import com.viajeo.repository.ClienteRepository;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepo;
    private final AutorizacionDatosRepository autorizacionRepo;
    private final UsuarioService usuarioService;
    private final Clock reloj;

    public ClienteService(ClienteRepository clienteRepo, AutorizacionDatosRepository autorizacionRepo,
            UsuarioService usuarioService, Clock reloj) {
        this.clienteRepo = clienteRepo;
        this.autorizacionRepo = autorizacionRepo;
        this.usuarioService = usuarioService;
        this.reloj = reloj;
    }

    /** Uso interno de otros services. */
    public Cliente buscar(Long id) {
        return clienteRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("No existe el cliente " + id));
    }

    /** Guarda el cliente y su autorización en una sola transacción: o se guardan los dos o ninguno. */
    @Transactional
    public ClienteResponse crear(ClienteRequest req, Long usuarioId) {
        exigirAceptada(req.autorizacion());
        String telefono = Textos.normalizarTelefono(req.telefono(), "telefono");
        if (clienteRepo.existsByTelefono(telefono)) {
            throw ApiException.conflicto("TELEFONO_DUPLICADO", "Ya existe un cliente con el teléfono " + telefono);
        }
        Cliente cliente = new Cliente();
        cliente.setNombres(req.nombres().trim());
        cliente.setApellidos(req.apellidos().trim());
        cliente.setTelefono(telefono);
        cliente.setEmail(Textos.limpiar(req.email()));
        cliente.setContactoEmergNombre(Textos.limpiar(req.contactoEmergNombre()));
        cliente.setContactoEmergTelefono(Textos.normalizarTelefono(req.contactoEmergTelefono(), "contactoEmergTelefono"));
        cliente.setPreferencias(Textos.limpiar(req.preferencias()));
        clienteRepo.save(cliente);
        AutorizacionDatos autorizacion = guardarAutorizacion(cliente, req.autorizacion(), usuarioId);
        return ClienteResponse.de(cliente, autorizacion);
    }

    /** Búsqueda por nombre, apellido o teléfono (RF6). Sin texto, lista todos. */
    @Transactional(readOnly = true)
    public List<ClienteResponse> listar(String q) {
        String texto = Textos.limpiar(q);
        List<Cliente> clientes = texto == null
                ? clienteRepo.findAllByOrderByNombresAscApellidosAsc()
                : clienteRepo.buscar(texto);
        return clientes.stream().map(c -> ClienteResponse.de(c, null)).toList();
    }

    @Transactional(readOnly = true)
    public ClienteResponse obtener(Long id) {
        Cliente cliente = buscar(id);
        AutorizacionDatos ultima = autorizacionRepo.findFirstByClienteIdOrderByFechaHoraDescIdDesc(id).orElse(null);
        return ClienteResponse.de(cliente, ultima);
    }

    /** No hay eliminación: los clientes tienen historial y soportes legales. */
    @Transactional
    public ClienteResponse actualizar(Long id, ClienteUpdateRequest req) {
        Cliente cliente = buscar(id);
        String telefono = Textos.normalizarTelefono(req.telefono(), "telefono");
        clienteRepo.findByTelefono(telefono).ifPresent(otro -> {
            if (!otro.getId().equals(id)) {
                throw ApiException.conflicto("TELEFONO_DUPLICADO", "Ya existe un cliente con el teléfono " + telefono);
            }
        });
        cliente.setNombres(req.nombres().trim());
        cliente.setApellidos(req.apellidos().trim());
        cliente.setTelefono(telefono);
        cliente.setEmail(Textos.limpiar(req.email()));
        cliente.setContactoEmergNombre(Textos.limpiar(req.contactoEmergNombre()));
        cliente.setContactoEmergTelefono(Textos.normalizarTelefono(req.contactoEmergTelefono(), "contactoEmergTelefono"));
        cliente.setPreferencias(Textos.limpiar(req.preferencias()));
        AutorizacionDatos ultima = autorizacionRepo.findFirstByClienteIdOrderByFechaHoraDescIdDesc(id).orElse(null);
        return ClienteResponse.de(cliente, ultima);
    }

    /** Nueva autorización, por ejemplo por cambio de versión de la política. */
    @Transactional
    public AutorizacionResponse registrarAutorizacion(Long clienteId, AutorizacionRequest req, Long usuarioId) {
        exigirAceptada(req);
        return AutorizacionResponse.de(guardarAutorizacion(buscar(clienteId), req, usuarioId));
    }

    private void exigirAceptada(AutorizacionRequest req) {
        if (!Boolean.TRUE.equals(req.aceptada())) {
            throw ApiException.regla("AUTORIZACION_REQUERIDA",
                    "No se puede registrar al cliente sin su autorización de tratamiento de datos");
        }
    }

    private AutorizacionDatos guardarAutorizacion(Cliente cliente, AutorizacionRequest req, Long usuarioId) {
        AutorizacionDatos autorizacion = new AutorizacionDatos();
        autorizacion.setCliente(cliente);
        autorizacion.setUsuario(usuarioService.buscar(usuarioId));
        autorizacion.setFechaHora(reloj.instant());
        autorizacion.setCanal(req.canal());
        autorizacion.setVersionPolitica(req.versionPolitica().trim());
        return autorizacionRepo.save(autorizacion);
    }
}
