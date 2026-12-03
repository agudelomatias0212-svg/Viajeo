package com.viajeo.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Aeropuerto. Su llave es el código IATA (ej. BOG).
 * La zona horaria permite convertir las horas locales de los vuelos a UTC.
 */
@Entity
@Table(name = "aeropuertos")
public class Aeropuerto {

    @Id
    @Column(name = "codigo_iata", length = 3)
    private String codigoIata;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 80)
    private String ciudad;

    /** Sirve para saber si un vuelo es nacional o internacional. */
    @Column(nullable = false, length = 60)
    private String pais;

    /** Ej.: America/Bogota, Europe/Madrid. */
    @Column(name = "zona_horaria", nullable = false, length = 40)
    private String zonaHoraria;

    public Aeropuerto() {
    }

    public Aeropuerto(String codigoIata, String nombre, String ciudad, String pais, String zonaHoraria) {
        this.codigoIata = codigoIata;
        this.nombre = nombre;
        this.ciudad = ciudad;
        this.pais = pais;
        this.zonaHoraria = zonaHoraria;
    }

    public String getCodigoIata() { return codigoIata; }
    public void setCodigoIata(String codigoIata) { this.codigoIata = codigoIata; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }

    public String getPais() { return pais; }
    public void setPais(String pais) { this.pais = pais; }

    public String getZonaHoraria() { return zonaHoraria; }
    public void setZonaHoraria(String zonaHoraria) { this.zonaHoraria = zonaHoraria; }
}
