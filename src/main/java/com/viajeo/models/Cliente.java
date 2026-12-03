package com.viajeo.models;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

/** Persona que compra (y paga) los viajes. */
@Entity
@Table(name = "clientes")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nombres;

    @Column(nullable = false, length = 80)
    private String apellidos;

    /** Formato internacional, por ejemplo +573001234567. */
    @Column(nullable = false, unique = true, length = 20)
    private String telefono;

    @Column(length = 120)
    private String email;

    @Column(name = "contacto_emerg_nombre", length = 120)
    private String contactoEmergNombre;

    @Column(name = "contacto_emerg_telefono", length = 20)
    private String contactoEmergTelefono;

    @Column(columnDefinition = "TEXT")
    private String preferencias;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private Instant fechaCreacion;

    @PrePersist
    void alCrear() {
        if (fechaCreacion == null) {
            fechaCreacion = Instant.now();
        }
    }

    public Cliente() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombres() { return nombres; }
    public void setNombres(String nombres) { this.nombres = nombres; }

    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getContactoEmergNombre() { return contactoEmergNombre; }
    public void setContactoEmergNombre(String contactoEmergNombre) { this.contactoEmergNombre = contactoEmergNombre; }

    public String getContactoEmergTelefono() { return contactoEmergTelefono; }
    public void setContactoEmergTelefono(String contactoEmergTelefono) { this.contactoEmergTelefono = contactoEmergTelefono; }

    public String getPreferencias() { return preferencias; }
    public void setPreferencias(String preferencias) { this.preferencias = preferencias; }

    public Instant getFechaCreacion() { return fechaCreacion; }
}
