package com.viajeo.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "reglas_tarea")
public class ReglaTarea {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "tipo_tarea", nullable = false, unique = true)
    private String tipoTarea;

    @Column(nullable = false)
    private Integer desplazamiento;

    @Column(nullable = false)
    private String unidad;

    private String descripcion;

    @Column(nullable = false)
    private Boolean activa = true;

    // Constructor por defecto (necesario para JPA y Jackson)
    public ReglaTarea() {
    }

    // --- Getters ---

    public Integer getId() {
        return id;
    }

    public String getTipoTarea() {
        return tipoTarea;
    }

    public Integer getDesplazamiento() {
        return desplazamiento;
    }

    public String getUnidad() {
        return unidad;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public Boolean getActiva() {
        return activa;
    }

    // --- Setters ---

    public void setId(Integer id) {
        this.id = id;
    }

    public void setTipoTarea(String tipoTarea) {
        this.tipoTarea = tipoTarea;
    }

    public void setDesplazamiento(Integer desplazamiento) {
        this.desplazamiento = desplazamiento;
    }

    public void setUnidad(String unidad) {
        this.unidad = unidad;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public void setActiva(Boolean activa) {
        this.activa = activa;
    }
}
