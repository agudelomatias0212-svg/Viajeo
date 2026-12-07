package com.viajeo.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "aerolineas")
public class Aerolinea {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true)
    private String nombre;

    @Column(name = "codigo_iata", unique = true)
    private String codigoIata;

    @Column(name = "horas_checkin", nullable = false)
    private Integer horasCheckin;

    @Column(nullable = false)
    private Boolean activa = true;

    // Constructor por defecto (necesario para JPA y Jackson)
    public Aerolinea() {
    }

    // --- Getters ---

    public Integer getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCodigoIata() {
        return codigoIata;
    }

    public Integer getHorasCheckin() {
        return horasCheckin;
    }

    public Boolean getActiva() {
        return activa;
    }

    // --- Setters ---

    public void setId(Integer id) {
        this.id = id;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public void setCodigoIata(String codigoIata) {
        this.codigoIata = codigoIata;
    }

    public void setHorasCheckin(Integer horasCheckin) {
        this.horasCheckin = horasCheckin;
    }

    public void setActiva(Boolean activa) {
        this.activa = activa;
    }
}
