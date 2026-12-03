package com.viajeo.models;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Un vuelo concreto dentro de un trayecto (ej. AV254 BOG-PTY).
 * Las horas se guardan en UTC; la API las recibe y muestra en la hora local de cada aeropuerto.
 */
@Entity
@Table(name = "segmentos_vuelo", uniqueConstraints = @UniqueConstraint(
        name = "uq_segmento_orden", columnNames = {"trayecto_id", "orden"}))
public class SegmentoVuelo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trayecto_id", nullable = false)
    private Trayecto trayecto;

    @Column(nullable = false)
    private int orden;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aerolinea_id", nullable = false)
    private Aerolinea aerolinea;

    /** Ej.: AV254. */
    @Column(name = "numero_vuelo", nullable = false, length = 10)
    private String numeroVuelo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "origen", nullable = false)
    private Aeropuerto origen;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destino", nullable = false)
    private Aeropuerto destino;

    @Column(name = "salida_utc", nullable = false)
    private Instant salidaUtc;

    @Column(name = "llegada_utc", nullable = false)
    private Instant llegadaUtc;

    public SegmentoVuelo() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Trayecto getTrayecto() { return trayecto; }
    public void setTrayecto(Trayecto trayecto) { this.trayecto = trayecto; }

    public int getOrden() { return orden; }
    public void setOrden(int orden) { this.orden = orden; }

    public Aerolinea getAerolinea() { return aerolinea; }
    public void setAerolinea(Aerolinea aerolinea) { this.aerolinea = aerolinea; }

    public String getNumeroVuelo() { return numeroVuelo; }
    public void setNumeroVuelo(String numeroVuelo) { this.numeroVuelo = numeroVuelo; }

    public Aeropuerto getOrigen() { return origen; }
    public void setOrigen(Aeropuerto origen) { this.origen = origen; }

    public Aeropuerto getDestino() { return destino; }
    public void setDestino(Aeropuerto destino) { this.destino = destino; }

    public Instant getSalidaUtc() { return salidaUtc; }
    public void setSalidaUtc(Instant salidaUtc) { this.salidaUtc = salidaUtc; }

    public Instant getLlegadaUtc() { return llegadaUtc; }
    public void setLlegadaUtc(Instant llegadaUtc) { this.llegadaUtc = llegadaUtc; }
}
