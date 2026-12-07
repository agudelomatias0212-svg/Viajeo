package com.viajeo.models;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "viajes")
public class Viaje {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "cliente_id", nullable = false)
    private Integer idCliente;

    @Column(name = "asesor_id", nullable = false)
    private Integer idAsesor;

    @Column(name = "tipo_venta", nullable = false)
    private String tipoVenta;

    @Column(nullable = false)
    private String estado = "COTIZADO";

    @Column(nullable = false)
    private String destino;

    private String observaciones;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    // Constructor por defecto (necesario para JPA y Jackson)
    public Viaje() {
    }

    // --- Getters ---

    public Integer getId() {
        return id;
    }

    public Integer getIdCliente() {
        return idCliente;
    }

    public Integer getIdAsesor() {
        return idAsesor;
    }

    public String getTipoVenta() {
        return tipoVenta;
    }

    public String getEstado() {
        return estado;
    }

    public String getDestino() {
        return destino;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    // --- Setters ---

    public void setId(Integer id) {
        this.id = id;
    }

    public void setIdCliente(Integer idCliente) {
        this.idCliente = idCliente;
    }

    public void setIdAsesor(Integer idAsesor) {
        this.idAsesor = idAsesor;
    }

    public void setTipoVenta(String tipoVenta) {
        this.tipoVenta = tipoVenta;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public void setDestino(String destino) {
        this.destino = destino;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
