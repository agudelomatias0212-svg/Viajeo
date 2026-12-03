package com.viajeo.models;

import java.time.Instant;

import com.viajeo.models.enums.EstadoTarea;
import com.viajeo.models.enums.MedioEntrega;
import com.viajeo.models.enums.OrigenTarea;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

/**
 * Algo que alguien de la agencia debe hacer antes de una fecha.
 * Las automáticas las crea el motor de tareas; su tipo se obtiene de la regla.
 */
@Entity
@Table(name = "tareas")
public class Tarea {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrigenTarea origen;

    /** Solo en automáticas. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "regla_id")
    private ReglaTarea regla;

    /** Solo en automáticas. Ej.: CHECKIN:TRAYECTO:12. Evita duplicados (RN10). */
    @Column(name = "clave_origen", unique = true, length = 60)
    private String claveOrigen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "viaje_id")
    private Viaje viaje;

    /** Solo si la tarea es de un cliente y NO de un viaje. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "responsable_id", nullable = false)
    private Usuario responsable;

    @Column(name = "vence_en", nullable = false)
    private Instant venceEn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoTarea estado = EstadoTarea.PENDIENTE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "completada_por")
    private Usuario completadaPor;

    @Column(name = "completada_en")
    private Instant completadaEn;

    /** Solo para ENTREGAR_PAQUETE. */
    @Enumerated(EnumType.STRING)
    @Column(name = "medio_entrega")
    private MedioEntrega medioEntrega;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private Instant fechaCreacion;

    @PrePersist
    void alCrear() {
        if (fechaCreacion == null) {
            fechaCreacion = Instant.now();
        }
    }

    public Tarea() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public OrigenTarea getOrigen() { return origen; }
    public void setOrigen(OrigenTarea origen) { this.origen = origen; }

    public ReglaTarea getRegla() { return regla; }
    public void setRegla(ReglaTarea regla) { this.regla = regla; }

    public String getClaveOrigen() { return claveOrigen; }
    public void setClaveOrigen(String claveOrigen) { this.claveOrigen = claveOrigen; }

    public Viaje getViaje() { return viaje; }
    public void setViaje(Viaje viaje) { this.viaje = viaje; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public Usuario getResponsable() { return responsable; }
    public void setResponsable(Usuario responsable) { this.responsable = responsable; }

    public Instant getVenceEn() { return venceEn; }
    public void setVenceEn(Instant venceEn) { this.venceEn = venceEn; }

    public EstadoTarea getEstado() { return estado; }
    public void setEstado(EstadoTarea estado) { this.estado = estado; }

    public Usuario getCompletadaPor() { return completadaPor; }
    public void setCompletadaPor(Usuario completadaPor) { this.completadaPor = completadaPor; }

    public Instant getCompletadaEn() { return completadaEn; }
    public void setCompletadaEn(Instant completadaEn) { this.completadaEn = completadaEn; }

    public MedioEntrega getMedioEntrega() { return medioEntrega; }
    public void setMedioEntrega(MedioEntrega medioEntrega) { this.medioEntrega = medioEntrega; }

    public Instant getFechaCreacion() { return fechaCreacion; }
}
