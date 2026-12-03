package com.viajeo.models;

import java.util.ArrayList;
import java.util.List;

import com.viajeo.models.enums.TipoTrayecto;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Un trayecto de un servicio de vuelo (ida, regreso o tramo de multidestino).
 * Tiene uno o varios segmentos (vuelos con conexión). El check-in se hace una vez por trayecto.
 */
@Entity
@Table(name = "trayectos", uniqueConstraints = @UniqueConstraint(
        name = "uq_trayecto_orden", columnNames = {"servicio_id", "orden"}))
public class Trayecto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "servicio_id", nullable = false)
    private Servicio servicio;

    @OneToMany(mappedBy = "trayecto", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orden ASC")
    private List<SegmentoVuelo> segmentos = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoTrayecto tipo;

    @Column(nullable = false)
    private int orden;

    public Trayecto() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Servicio getServicio() { return servicio; }
    public void setServicio(Servicio servicio) { this.servicio = servicio; }

    public List<SegmentoVuelo> getSegmentos() { return segmentos; }
    public void setSegmentos(List<SegmentoVuelo> segmentos) { this.segmentos = segmentos; }

    public TipoTrayecto getTipo() { return tipo; }
    public void setTipo(TipoTrayecto tipo) { this.tipo = tipo; }

    public int getOrden() { return orden; }
    public void setOrden(int orden) { this.orden = orden; }
}
