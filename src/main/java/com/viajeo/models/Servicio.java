package com.viajeo.models;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "servicios")
public class Servicio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "viaje_id", nullable = false)
    private Integer idViaje;

    @Column(name = "proveedor_id")
    private Integer idProveedor;

    @Column(nullable = false)
    private String tipo;

    @Column(nullable = false)
    private String descripcion;

    @Column(name = "codigo_reserva")
    private String codigoReserva;

    @Column(name = "fecha_inicio")
    private LocalDateTime fechaInicio;

    @Column(name = "fecha_fin")
    private LocalDateTime fechaFin;

    @Column(name = "precio_cliente", nullable = false)
    private Double precioCliente;

    @Column(name = "costo_cotizado", nullable = false)
    private Double costoCotizado;

    @Column(name = "costo_real")
    private Double costoReal;

    // Constructor por defecto (necesario para JPA y Jackson)
    public Servicio() {
    }

    // --- Getters ---

    public Integer getId() {
        return id;
    }

    public Integer getIdViaje() {
        return idViaje;
    }

    public Integer getIdProveedor() {
        return idProveedor;
    }

    public String getTipo() {
        return tipo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getCodigoReserva() {
        return codigoReserva;
    }

    public LocalDateTime getFechaInicio() {
        return fechaInicio;
    }

    public LocalDateTime getFechaFin() {
        return fechaFin;
    }

    public Double getPrecioCliente() {
        return precioCliente;
    }

    public Double getCostoCotizado() {
        return costoCotizado;
    }

    public Double getCostoReal() {
        return costoReal;
    }

    // --- Setters ---

    public void setId(Integer id) {
        this.id = id;
    }

    public void setIdViaje(Integer idViaje) {
        this.idViaje = idViaje;
    }

    public void setIdProveedor(Integer idProveedor) {
        this.idProveedor = idProveedor;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public void setCodigoReserva(String codigoReserva) {
        this.codigoReserva = codigoReserva;
    }

    public void setFechaInicio(LocalDateTime fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public void setFechaFin(LocalDateTime fechaFin) {
        this.fechaFin = fechaFin;
    }

    public void setPrecioCliente(Double precioCliente) {
        this.precioCliente = precioCliente;
    }

    public void setCostoCotizado(Double costoCotizado) {
        this.costoCotizado = costoCotizado;
    }

    public void setCostoReal(Double costoReal) {
        this.costoReal = costoReal;
    }
}
