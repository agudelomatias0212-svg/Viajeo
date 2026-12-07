package com.viajeo.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "viaje_pasajero")
public class ViajePasajero {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "viaje_id", nullable = false)
    private Integer idViaje;

    @Column(name = "pasajero_id", nullable = false)
    private Integer idPasajero;

    // Constructor por defecto (necesario para JPA y Jackson)
    public ViajePasajero() {
    }

    // --- Getters ---

    public Integer getId() {
        return id;
    }

    public Integer getIdViaje() {
        return idViaje;
    }

    public Integer getIdPasajero() {
        return idPasajero;
    }

    // --- Setters ---

    public void setId(Integer id) {
        this.id = id;
    }

    public void setIdViaje(Integer idViaje) {
        this.idViaje = idViaje;
    }

    public void setIdPasajero(Integer idPasajero) {
        this.idPasajero = idPasajero;
    }
}
