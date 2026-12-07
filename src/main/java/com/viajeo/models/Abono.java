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
@Table(name = "abonos")
public class Abono {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "viaje_id", nullable = false)
    private Integer idViaje;

    @Column(name = "usuario_id", nullable = false)
    private Integer idUsuario;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false)
    private Double valor;

    @Column(name = "medio_pago", nullable = false)
    private String medioPago;

    private String referencia;

    @Column(name = "fecha_registro")
    private LocalDateTime fechaRegistro;

    // Constructor por defecto (necesario para JPA y Jackson)
    public Abono() {
    }

    // --- Getters ---

    public Integer getId() {
        return id;
    }

    public Integer getIdViaje() {
        return idViaje;
    }

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public Double getValor() {
        return valor;
    }

    public String getMedioPago() {
        return medioPago;
    }

    public String getReferencia() {
        return referencia;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    // --- Setters ---

    public void setId(Integer id) {
        this.id = id;
    }

    public void setIdViaje(Integer idViaje) {
        this.idViaje = idViaje;
    }

    public void setIdUsuario(Integer idUsuario) {
        this.idUsuario = idUsuario;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public void setValor(Double valor) {
        this.valor = valor;
    }

    public void setMedioPago(String medioPago) {
        this.medioPago = medioPago;
    }

    public void setReferencia(String referencia) {
        this.referencia = referencia;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }
}
