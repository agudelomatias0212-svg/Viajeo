package com.viajeo.controller;

import java.time.Instant;
import java.time.LocalDateTime;

import com.viajeo.Zonas;
import com.viajeo.models.Cliente;
import com.viajeo.models.Tarea;
import com.viajeo.models.Usuario;
import com.viajeo.models.enums.EstadoTarea;
import com.viajeo.models.enums.MedioEntrega;
import com.viajeo.models.enums.OrigenTarea;
import com.viajeo.models.enums.TipoTarea;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Las horas de las tareas van en hora de Bogotá. */
public final class TareaDto {

    private TareaDto() {
    }

    /** Tarea manual. Puede ir ligada a un viaje o a un cliente, no a los dos. */
    public record TareaRequest(
            @NotBlank @Size(max = 150) String titulo,
            String descripcion,
            @NotNull LocalDateTime venceEn,
            Long responsableId,
            Long viajeId,
            Long clienteId) {
    }

    /** En las automáticas solo se usan responsableId y descripcion. */
    public record TareaUpdateRequest(
            @Size(max = 150) String titulo,
            String descripcion,
            LocalDateTime venceEn,
            Long responsableId) {
    }

    /** medioEntrega es obligatorio solo al completar "entregar paquete". */
    public record CompletarRequest(MedioEntrega medioEntrega) {
    }

    public record TareaResponse(Long id, String titulo, String descripcion, OrigenTarea origen, TipoTarea tipo,
            EstadoTarea estado, LocalDateTime venceEn, boolean vencida, Long viajeId, String viajeDestino,
            Long clienteId, String cliente, Long responsableId, String responsable, String completadaPor,
            LocalDateTime completadaEn, MedioEntrega medioEntrega) {

        public static TareaResponse de(Tarea t, Instant ahora) {
            Cliente cliente = t.getViaje() != null ? t.getViaje().getCliente() : t.getCliente();
            return new TareaResponse(t.getId(), t.getTitulo(), t.getDescripcion(), t.getOrigen(),
                    t.getRegla() == null ? null : t.getRegla().getTipoTarea(),
                    t.getEstado(),
                    LocalDateTime.ofInstant(t.getVenceEn(), Zonas.BOGOTA),
                    t.getEstado() == EstadoTarea.PENDIENTE && t.getVenceEn().isBefore(ahora),
                    t.getViaje() == null ? null : t.getViaje().getId(),
                    t.getViaje() == null ? null : t.getViaje().getDestino(),
                    cliente == null ? null : cliente.getId(),
                    cliente == null ? null : cliente.getNombres() + " " + cliente.getApellidos(),
                    t.getResponsable().getId(), nombre(t.getResponsable()), nombre(t.getCompletadaPor()),
                    t.getCompletadaEn() == null ? null : LocalDateTime.ofInstant(t.getCompletadaEn(), Zonas.BOGOTA),
                    t.getMedioEntrega());
        }

        private static String nombre(Usuario u) {
            return u == null ? null : u.getNombres() + " " + u.getApellidos();
        }
    }
}
