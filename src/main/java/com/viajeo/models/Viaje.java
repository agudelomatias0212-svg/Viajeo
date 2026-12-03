package com.viajeo.models;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.viajeo.models.enums.EstadoViaje;
import com.viajeo.models.enums.TipoVenta;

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
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

/**
 * Una venta: lo que el cliente compra para uno o varios pasajeros.
 * Total, saldo, ganancia, fechas del viaje y "en curso"/"finalizado" NO se guardan: se calculan.
 */
@Entity
@Table(name = "viajes")
public class Viaje {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Quien paga. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    /** Asesor responsable; las tareas automáticas se le asignan a él. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asesor_id", nullable = false)
    private Usuario asesor;

    /** Tabla intermedia viaje_pasajero (PK compuesta viaje_id + pasajero_id). */
    @ManyToMany
    @JoinTable(name = "viaje_pasajero",
            joinColumns = @JoinColumn(name = "viaje_id"),
            inverseJoinColumns = @JoinColumn(name = "pasajero_id"))
    private Set<Pasajero> pasajeros = new HashSet<>();

    @OneToMany(mappedBy = "viaje", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Servicio> servicios = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_venta", nullable = false)
    private TipoVenta tipoVenta;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoViaje estado = EstadoViaje.COTIZADO;

    /** Nombre descriptivo de la venta (ej. "Cancún"). No se usa en cálculos. */
    @Column(nullable = false, length = 120)
    private String destino;

    /** Pactada con el cliente. Obligatoria para confirmar si hay saldo. */
    @Column(name = "fecha_limite_pago")
    private LocalDate fechaLimitePago;

    /** Lo que gana la agencia por la venta. */
    @Column(name = "cargo_asesoria", nullable = false, precision = 12, scale = 2)
    private BigDecimal cargoAsesoria = BigDecimal.ZERO;

    @Column(name = "url_carpeta_drive", length = 500)
    private String urlCarpetaDrive;

    @Column(columnDefinition = "TEXT")
    private String observaciones;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private Instant fechaCreacion;

    @Column(name = "fecha_confirmacion")
    private Instant fechaConfirmacion;

    @Column(name = "fecha_cancelacion")
    private Instant fechaCancelacion;

    @PrePersist
    void alCrear() {
        if (fechaCreacion == null) {
            fechaCreacion = Instant.now();
        }
    }

    public Viaje() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public Usuario getAsesor() { return asesor; }
    public void setAsesor(Usuario asesor) { this.asesor = asesor; }

    public Set<Pasajero> getPasajeros() { return pasajeros; }
    public void setPasajeros(Set<Pasajero> pasajeros) { this.pasajeros = pasajeros; }

    public List<Servicio> getServicios() { return servicios; }
    public void setServicios(List<Servicio> servicios) { this.servicios = servicios; }

    public TipoVenta getTipoVenta() { return tipoVenta; }
    public void setTipoVenta(TipoVenta tipoVenta) { this.tipoVenta = tipoVenta; }

    public EstadoViaje getEstado() { return estado; }
    public void setEstado(EstadoViaje estado) { this.estado = estado; }

    public String getDestino() { return destino; }
    public void setDestino(String destino) { this.destino = destino; }

    public LocalDate getFechaLimitePago() { return fechaLimitePago; }
    public void setFechaLimitePago(LocalDate fechaLimitePago) { this.fechaLimitePago = fechaLimitePago; }

    public BigDecimal getCargoAsesoria() { return cargoAsesoria; }
    public void setCargoAsesoria(BigDecimal cargoAsesoria) { this.cargoAsesoria = cargoAsesoria; }

    public String getUrlCarpetaDrive() { return urlCarpetaDrive; }
    public void setUrlCarpetaDrive(String urlCarpetaDrive) { this.urlCarpetaDrive = urlCarpetaDrive; }

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }

    public Instant getFechaCreacion() { return fechaCreacion; }

    public Instant getFechaConfirmacion() { return fechaConfirmacion; }
    public void setFechaConfirmacion(Instant fechaConfirmacion) { this.fechaConfirmacion = fechaConfirmacion; }

    public Instant getFechaCancelacion() { return fechaCancelacion; }
    public void setFechaCancelacion(Instant fechaCancelacion) { this.fechaCancelacion = fechaCancelacion; }
}
