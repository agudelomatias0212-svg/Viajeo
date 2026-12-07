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

    @Column(name = "viaje_id", nullable = false)
    private Integer idViaje;

    @Column(name = "servicio_id", nullable = false)
    private Integer idServicio;

    @Column(name = "responsable_id", nullable = false)
    private Integer idResponsable;

    @Column(nullable = false)
    private String tipo;

    @Column(nullable = false)
    private String titulo;

    @Column(name = "vence_en", nullable = false)
    private LocalDateTime venceEn;

    @Column(nullable = false)
    private String estado = "PENDIENTE";

    @Column(name = "completada_por")
    private Integer completadaPor;

    @Column(name = "completada_en")
    private LocalDateTime completadaEn;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    // Constructor por defecto (necesario para JPA y Jackson)
    public Tarea() {
    }

    // --- Getters ---

    public Integer getId() {
        return id;
    }

    public Integer getIdViaje() {
        return idViaje;
    }

    public Integer getIdServicio() {
        return idServicio;
    }

    public Integer getIdResponsable() {
        return idResponsable;
    }

    public String getTipo() {
        return tipo;
    }

    public String getTitulo() {
        return titulo;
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

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    // --- Setters ---

    public void setId(Integer id) {
        this.id = id;
    }

    public void setIdViaje(Integer idViaje) {
        this.idViaje = idViaje;
    }

    public void setIdServicio(Integer idServicio) {
        this.idServicio = idServicio;
    }

    public void setIdResponsable(Integer idResponsable) {
        this.idResponsable = idResponsable;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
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

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
