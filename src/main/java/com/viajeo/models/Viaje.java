package com.viajeo.models;

import java.time.LocalDate;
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

    @Column(name = "fecha_limite_pago")
    private LocalDate fechaLimitePago;

    @Column(name = "cargo_asesoria", nullable = false)
    private Double cargoAsesoria = 0.0;

    @Column(name = "url_carpeta_drive")
    private String urlCarpetaDrive;

    private String observaciones;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_confirmacion")
    private LocalDateTime fechaConfirmacion;

    @Column(name = "fecha_cancelacion")
    private LocalDateTime fechaCancelacion;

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

    public LocalDate getFechaLimitePago() {
        return fechaLimitePago;
    }

    public Double getCargoAsesoria() {
        return cargoAsesoria;
    }

    public String getUrlCarpetaDrive() {
        return urlCarpetaDrive;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public LocalDateTime getFechaConfirmacion() {
        return fechaConfirmacion;
    }

    public LocalDateTime getFechaCancelacion() {
        return fechaCancelacion;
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

    public void setFechaLimitePago(LocalDate fechaLimitePago) {
        this.fechaLimitePago = fechaLimitePago;
    }

    public void setCargoAsesoria(Double cargoAsesoria) {
        this.cargoAsesoria = cargoAsesoria;
    }

    public void setUrlCarpetaDrive(String urlCarpetaDrive) {
        this.urlCarpetaDrive = urlCarpetaDrive;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public void setFechaConfirmacion(LocalDateTime fechaConfirmacion) {
        this.fechaConfirmacion = fechaConfirmacion;
    }

    public void setFechaCancelacion(LocalDateTime fechaCancelacion) {
        this.fechaCancelacion = fechaCancelacion;
    }
}
