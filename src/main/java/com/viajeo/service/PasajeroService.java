package com.viajeo.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.viajeo.dto.PasajeroDto.PasajeroRequest;
import com.viajeo.dto.PasajeroDto.PasajeroResponse;
import com.viajeo.exception.ApiException;
import com.viajeo.models.Pasajero;
import com.viajeo.repository.PasajeroRepository;

@Service
public class PasajeroService {

    private final PasajeroRepository pasajeroRepo;
    private final ClienteService clienteService;

    public PasajeroService(PasajeroRepository pasajeroRepo, ClienteService clienteService) {
        this.pasajeroRepo = pasajeroRepo;
        this.clienteService = clienteService;
    }

    /** Uso interno de otros services. */
    public Pasajero buscar(Long id) {
        return pasajeroRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("No existe el pasajero " + id));
    }

    @Transactional
    public PasajeroResponse crear(PasajeroRequest req) {
        Pasajero pasajero = new Pasajero();
        aplicar(pasajero, req);
        return PasajeroResponse.de(pasajeroRepo.save(pasajero));
    }

    /** Con documento busca coincidencias exactas (para no crear duplicados); sin él, lista todos. */
    @Transactional(readOnly = true)
    public List<PasajeroResponse> listar(String documento) {
        String numero = Textos.limpiar(documento);
        List<Pasajero> pasajeros = numero == null
                ? pasajeroRepo.findAllByOrderByNombresAscApellidosAsc()
                : pasajeroRepo.findByNumeroDocumento(numero);
        return pasajeros.stream().map(PasajeroResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public PasajeroResponse obtener(Long id) {
        return PasajeroResponse.de(buscar(id));
    }

    @Transactional
    public PasajeroResponse actualizar(Long id, PasajeroRequest req) {
        Pasajero pasajero = buscar(id);
        aplicar(pasajero, req);
        return PasajeroResponse.de(pasajero);
    }

    private void aplicar(Pasajero pasajero, PasajeroRequest req) {
        String numero = req.numeroDocumento().trim();
        pasajeroRepo.findByTipoDocumentoAndNumeroDocumento(req.tipoDocumento(), numero).ifPresent(otro -> {
            if (!otro.getId().equals(pasajero.getId())) {
                throw ApiException.conflicto("DOCUMENTO_DUPLICADO",
                        "Ya existe un pasajero con " + req.tipoDocumento() + " " + numero + " (id " + otro.getId() + ")");
            }
        });
        if (req.clienteId() == null) {
            pasajero.setCliente(null);
        } else {
            pasajeroRepo.findByClienteId(req.clienteId()).ifPresent(otro -> {
                if (!otro.getId().equals(pasajero.getId())) {
                    throw ApiException.conflicto("CLIENTE_YA_ES_PASAJERO",
                            "Ese cliente ya está registrado como pasajero (id " + otro.getId() + ")");
                }
            });
            pasajero.setCliente(clienteService.buscar(req.clienteId()));
        }
        pasajero.setNombres(req.nombres().trim());
        pasajero.setApellidos(req.apellidos().trim());
        pasajero.setTipoDocumento(req.tipoDocumento());
        pasajero.setNumeroDocumento(numero);
        pasajero.setFechaNacimiento(req.fechaNacimiento());
        pasajero.setTelefono(Textos.normalizarTelefono(req.telefono(), "telefono"));
        pasajero.setContactoEmergNombre(Textos.limpiar(req.contactoEmergNombre()));
        pasajero.setContactoEmergTelefono(Textos.normalizarTelefono(req.contactoEmergTelefono(), "contactoEmergTelefono"));
    }
}
