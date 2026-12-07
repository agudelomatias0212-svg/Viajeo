package com.viajeo.models;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tareas")
public class Tarea {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false)
    private String titulo;

    private String descripcion;

    @Column(nullable = false)
    private String origen = "MANUAL";

    @Column(name = "regla_id")
    private Integer idRegla;

    @Column(name = "clave_origen", unique = true)
    private String claveOrigen;

    @Column(name = "viaje_id")
    private Integer idViaje;

    @Column(name = "cliente_id")
    private Integer idCliente;

    @Column(name = "responsable_id", nullable = false)
    private Integer idResponsable;

    @Column(name = "vence_en", nullable = false)
    private LocalDateTime venceEn;

    @Column(nullable = false)
    private String estado = "PENDIENTE";

    @Column(name = "completada_por")
    private Integer completadaPor;

    @Column(name = "completada_en")
    private LocalDateTime completadaEn;

    @Column(name = "medio_entrega")
    private String medioEntrega;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    // Constructor por defecto (necesario para JPA y Jackson)
    public Tarea() {
    }

    // --- Getters ---

    public Integer getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getOrigen() {
        return origen;
    }

    public Integer getIdRegla() {
        return idRegla;
    }

    public String getClaveOrigen() {
        return claveOrigen;
    }

    public Integer getIdViaje() {
        return idViaje;
    }

    public Integer getIdCliente() {
        return idCliente;
    }

    public Integer getIdResponsable() {
        return idResponsable;
    }

    public LocalDateTime getVenceEn() {
        return venceEn;
    }

    public String getEstado() {
        return estado;
    }

    public Integer getCompletadaPor() {
        return completadaPor;
    }

    public LocalDateTime getCompletadaEn() {
        return completadaEn;
    }

    public String getMedioEntrega() {
        return medioEntrega;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    // --- Setters ---

    public void setId(Integer id) {
        this.id = id;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public void setOrigen(String origen) {
        this.origen = origen;
    }

    public void setIdRegla(Integer idRegla) {
        this.idRegla = idRegla;
    }

    public void setClaveOrigen(String claveOrigen) {
        this.claveOrigen = claveOrigen;
    }

    public void setIdViaje(Integer idViaje) {
        this.idViaje = idViaje;
    }

    public void setIdCliente(Integer idCliente) {
        this.idCliente = idCliente;
    }

    public void setIdResponsable(Integer idResponsable) {
        this.idResponsable = idResponsable;
    }

    public void setVenceEn(LocalDateTime venceEn) {
        this.venceEn = venceEn;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public void setCompletadaPor(Integer completadaPor) {
        this.completadaPor = completadaPor;
    }

    public void setCompletadaEn(LocalDateTime completadaEn) {
        this.completadaEn = completadaEn;
    }

    public void setMedioEntrega(String medioEntrega) {
        this.medioEntrega = medioEntrega;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
