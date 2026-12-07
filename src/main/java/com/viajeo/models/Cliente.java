package com.viajeo.models;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "clientes")
public class Cliente {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false)
    private String nombres;

    @Column(nullable = false)
    private String apellidos;

    @Column(nullable = false, unique = true)
    private String telefono;

    private String email;

    @Column(name = "contacto_emerg_nombre")
    private String contactoEmergNombre;

    @Column(name = "contacto_emerg_telefono")
    private String contactoEmergTelefono;

    private String preferencias;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    // Constructor por defecto (necesario para JPA y Jackson)
    public Cliente() {
    }

    // --- Getters ---

    public Integer getId() {
        return id;
    }

    public String getNombres() {
        return nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public String getTelefono() {
        return telefono;
    }

    public String getEmail() {
        return email;
    }

    public String getContactoEmergNombre() {
        return contactoEmergNombre;
    }

    public String getContactoEmergTelefono() {
        return contactoEmergTelefono;
    }

    public String getPreferencias() {
        return preferencias;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    // --- Setters ---

    public void setId(Integer id) {
        this.id = id;
    }

    public void setNombres(String nombres) {
        this.nombres = nombres;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setContactoEmergNombre(String contactoEmergNombre) {
        this.contactoEmergNombre = contactoEmergNombre;
    }

    public void setContactoEmergTelefono(String contactoEmergTelefono) {
        this.contactoEmergTelefono = contactoEmergTelefono;
    }

    public void setPreferencias(String preferencias) {
        this.preferencias = preferencias;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
