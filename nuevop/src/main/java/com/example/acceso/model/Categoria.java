package com.example.acceso.model;

import jakarta.persistence.*;

@Entity
@Table(name = "categorias")
// Entidad para representar las categorías de productos
public class Categoria {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;

    @Column(name = "activo", nullable = false)
    private Boolean activo = true;
    @Column(nullable = false)
    private Integer estado = 1;

    public Categoria() {}
// Getters y Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }
    public Integer getEstado() { return estado; }
    public void setEstado(Integer estado) { this.estado = estado; }
}
