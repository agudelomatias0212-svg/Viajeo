package com.viajeo.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "trayectos")
public class Trayecto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "servicio_id", nullable = false)
    private Integer idServicio;

    @Column(nullable = false)
    private String tipo;

    @Column(nullable = false)
    private Integer orden;

    // Constructor por defecto (necesario para JPA y Jackson)
    public Trayecto() {
    }

    // --- Getters ---

    public Integer getId() {
        return id;
    }

    public Integer getIdServicio() {
        return idServicio;
    }

    public String getTipo() {
        return tipo;
    }

    public Integer getOrden() {
        return orden;
    }

    // --- Setters ---

    public void setId(Integer id) {
        this.id = id;
    }

    public void setIdServicio(Integer idServicio) {
        this.idServicio = idServicio;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public void setOrden(Integer orden) {
        this.orden = orden;
    }
}
