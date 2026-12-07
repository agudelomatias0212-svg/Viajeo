package com.viajeo.models;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "autorizaciones_datos")
public class AutorizacionDatos {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "cliente_id", nullable = false)
    private Integer idCliente;

    @Column(name = "usuario_id", nullable = false)
    private Integer idUsuario;

    @Column(name = "fecha_hora")
    private LocalDateTime fechaHora;

    @Column(nullable = false)
    private String canal;

    @Column(name = "version_politica", nullable = false)
    private String versionPolitica;

    // Constructor por defecto (necesario para JPA y Jackson)
    public AutorizacionDatos() {
    }

    // --- Getters ---

    public Integer getId() {
        return id;
    }

    public Integer getIdCliente() {
        return idCliente;
    }

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public String getCanal() {
        return canal;
    }

    public String getVersionPolitica() {
        return versionPolitica;
    }

    // --- Setters ---

    public void setId(Integer id) {
        this.id = id;
    }

    public void setIdCliente(Integer idCliente) {
        this.idCliente = idCliente;
    }

    public void setIdUsuario(Integer idUsuario) {
        this.idUsuario = idUsuario;
    }

    public void setFechaHora(LocalDateTime fechaHora) {
        this.fechaHora = fechaHora;
    }

    public void setCanal(String canal) {
        this.canal = canal;
    }

    public void setVersionPolitica(String versionPolitica) {
        this.versionPolitica = versionPolitica;
    }
}
