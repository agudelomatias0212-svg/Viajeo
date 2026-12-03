package com.viajeo.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Aerolínea, con las horas antes del vuelo en que se habilita el check-in (RF35). */
@Entity
@Table(name = "aerolineas")
public class Aerolinea {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String nombre;

    /** Ej.: AV, CM, LA. */
    @Column(name = "codigo_iata", unique = true, length = 2)
    private String codigoIata;

    /** Horas antes del vuelo en que se habilita el check-in. */
    @Column(name = "horas_checkin", nullable = false)
    private int horasCheckin;

    @Column(nullable = false)
    private boolean activa = true;

    public Aerolinea() {
    }

    public Aerolinea(String nombre, String codigoIata, int horasCheckin) {
        this.nombre = nombre;
        this.codigoIata = codigoIata;
        this.horasCheckin = horasCheckin;
        this.activa = true;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getCodigoIata() { return codigoIata; }
    public void setCodigoIata(String codigoIata) { this.codigoIata = codigoIata; }

    public int getHorasCheckin() { return horasCheckin; }
    public void setHorasCheckin(int horasCheckin) { this.horasCheckin = horasCheckin; }

    public boolean isActiva() { return activa; }
    public void setActiva(boolean activa) { this.activa = activa; }
}
