package com.viajeo.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "aeropuertos")
public class Aeropuerto {
    @Id
    @Column(name = "codigo_iata")
    private String codigoIata;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String ciudad;

    @Column(nullable = false)
    private String pais;

    @Column(name = "zona_horaria", nullable = false)
    private String zonaHoraria;

    // Constructor por defecto (necesario para JPA y Jackson)
    public Aeropuerto() {
    }

    // --- Getters ---

    public String getCodigoIata() {
        return codigoIata;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCiudad() {
        return ciudad;
    }

    public String getPais() {
        return pais;
    }

    public String getZonaHoraria() {
        return zonaHoraria;
    }

    // --- Setters ---

    public void setCodigoIata(String codigoIata) {
        this.codigoIata = codigoIata;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public void setPais(String pais) {
        this.pais = pais;
    }

    public void setZonaHoraria(String zonaHoraria) {
        this.zonaHoraria = zonaHoraria;
    }
}
