package com.viajeo.models;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "segmentos_vuelo")
public class SegmentoVuelo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "trayecto_id", nullable = false)
    private Integer idTrayecto;

    @Column(nullable = false)
    private Integer orden;

    @Column(name = "aerolinea_id", nullable = false)
    private Integer idAerolinea;

    @Column(name = "numero_vuelo", nullable = false)
    private String numeroVuelo;

    @Column(nullable = false)
    private String origen;

    @Column(nullable = false)
    private String destino;

    @Column(nullable = false)
    private LocalDateTime salida;

    @Column(nullable = false)
    private LocalDateTime llegada;

    // Constructor por defecto (necesario para JPA y Jackson)
    public SegmentoVuelo() {
    }

    // --- Getters ---

    public Integer getId() {
        return id;
    }

    public Integer getIdTrayecto() {
        return idTrayecto;
    }

    public Integer getOrden() {
        return orden;
    }

    public Integer getIdAerolinea() {
        return idAerolinea;
    }

    public String getNumeroVuelo() {
        return numeroVuelo;
    }

    public String getOrigen() {
        return origen;
    }

    public String getDestino() {
        return destino;
    }

    public LocalDateTime getSalida() {
        return salida;
    }

    public LocalDateTime getLlegada() {
        return llegada;
    }

    // --- Setters ---

    public void setId(Integer id) {
        this.id = id;
    }

    public void setIdTrayecto(Integer idTrayecto) {
        this.idTrayecto = idTrayecto;
    }

    public void setOrden(Integer orden) {
        this.orden = orden;
    }

    public void setIdAerolinea(Integer idAerolinea) {
        this.idAerolinea = idAerolinea;
    }

    public void setNumeroVuelo(String numeroVuelo) {
        this.numeroVuelo = numeroVuelo;
    }

    public void setOrigen(String origen) {
        this.origen = origen;
    }

    public void setDestino(String destino) {
        this.destino = destino;
    }

    public void setSalida(LocalDateTime salida) {
        this.salida = salida;
    }

    public void setLlegada(LocalDateTime llegada) {
        this.llegada = llegada;
    }
}
