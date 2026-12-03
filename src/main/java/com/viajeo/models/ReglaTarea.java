package com.viajeo.models;

import com.viajeo.models.enums.TipoTarea;
import com.viajeo.models.enums.UnidadTiempo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Cuándo vence cada tipo de tarea automática respecto a su evento. */
@Entity
@Table(name = "reglas_tarea")
public class ReglaTarea {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_tarea", nullable = false, unique = true)
    private TipoTarea tipoTarea;

    /**
     * Negativo = antes del evento; positivo = después.
     * Para CHECKIN es el valor por defecto de aerolíneas nuevas.
     */
    @Column(nullable = false)
    private int desplazamiento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UnidadTiempo unidad;

    @Column(length = 255)
    private String descripcion;

    /** Si está inactiva no genera tareas. */
    @Column(nullable = false)
    private boolean activa = true;

    public ReglaTarea() {
    }

    public ReglaTarea(TipoTarea tipoTarea, int desplazamiento, UnidadTiempo unidad, String descripcion) {
        this.tipoTarea = tipoTarea;
        this.desplazamiento = desplazamiento;
        this.unidad = unidad;
        this.descripcion = descripcion;
        this.activa = true;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public TipoTarea getTipoTarea() { return tipoTarea; }
    public void setTipoTarea(TipoTarea tipoTarea) { this.tipoTarea = tipoTarea; }

    public int getDesplazamiento() { return desplazamiento; }
    public void setDesplazamiento(int desplazamiento) { this.desplazamiento = desplazamiento; }

    public UnidadTiempo getUnidad() { return unidad; }
    public void setUnidad(UnidadTiempo unidad) { this.unidad = unidad; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public boolean isActiva() { return activa; }
    public void setActiva(boolean activa) { this.activa = activa; }
}
