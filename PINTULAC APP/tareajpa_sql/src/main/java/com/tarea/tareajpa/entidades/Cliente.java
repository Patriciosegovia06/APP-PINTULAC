package com.tarea.tareajpa.entidades;

import jakarta.persistence.*;

@Entity
@Table(name = "cliente")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(unique = true, length = 120)
    private String correo;

    // Uno a uno: cada cliente tiene un perfil. Al borrar el cliente se borra su perfil.
    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "perfil_id", unique = true)
    private PerfilCliente perfil;

    public Cliente() {
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public PerfilCliente getPerfil() { return perfil; }
    public void setPerfil(PerfilCliente perfil) { this.perfil = perfil; }
}
