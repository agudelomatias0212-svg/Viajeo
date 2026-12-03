package com.viajeo.models;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.viajeo.models.enums.TipoServicio;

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

/** Cada cosa que incluye un viaje: vuelo, hotel, traslado, seguro, actividad u otro. */
@Entity
@Table(name = "servicios")
public class Servicio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "viaje_id", nullable = false)
    private Viaje viaje;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proveedor_id")
    private Proveedor proveedor;

    /** Solo en servicios VUELO. */
    @OneToMany(mappedBy = "servicio", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orden ASC")
    private List<Trayecto> trayectos = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoServicio tipo;

    @Column(nullable = false, length = 255)
    private String descripcion;

    /** Localizador o número de reserva. */
    @Column(name = "codigo_reserva", length = 30)
    private String codigoReserva;

    /** Hora local del destino. Vacía en VUELO (sus fechas salen de los segmentos). */
    @Column(name = "fecha_inicio")
    private LocalDateTime fechaInicio;

    /** Hora local del destino. */
    @Column(name = "fecha_fin")
    private LocalDateTime fechaFin;

    /** Lo que se le cobra al cliente. */
    @Column(name = "precio_cliente", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioCliente;

    /** Costo calculado al cotizar. */
    @Column(name = "costo_cotizado", nullable = false, precision = 12, scale = 2)
    private BigDecimal costoCotizado;

    /** Lo que finalmente se pagó al proveedor. */
    @Column(name = "costo_real", precision = 12, scale = 2)
    private BigDecimal costoReal;

    public Servicio() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Viaje getViaje() { return viaje; }
    public void setViaje(Viaje viaje) { this.viaje = viaje; }

    public Proveedor getProveedor() { return proveedor; }
    public void setProveedor(Proveedor proveedor) { this.proveedor = proveedor; }

    public List<Trayecto> getTrayectos() { return trayectos; }
    public void setTrayectos(List<Trayecto> trayectos) { this.trayectos = trayectos; }

    public TipoServicio getTipo() { return tipo; }
    public void setTipo(TipoServicio tipo) { this.tipo = tipo; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getCodigoReserva() { return codigoReserva; }
    public void setCodigoReserva(String codigoReserva) { this.codigoReserva = codigoReserva; }

    public LocalDateTime getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDateTime fechaInicio) { this.fechaInicio = fechaInicio; }

    public LocalDateTime getFechaFin() { return fechaFin; }
    public void setFechaFin(LocalDateTime fechaFin) { this.fechaFin = fechaFin; }

    public BigDecimal getPrecioCliente() { return precioCliente; }
    public void setPrecioCliente(BigDecimal precioCliente) { this.precioCliente = precioCliente; }

    public BigDecimal getCostoCotizado() { return costoCotizado; }
    public void setCostoCotizado(BigDecimal costoCotizado) { this.costoCotizado = costoCotizado; }

    public BigDecimal getCostoReal() { return costoReal; }
    public void setCostoReal(BigDecimal costoReal) { this.costoReal = costoReal; }
}
