package com.example.acceso.model;

import jakarta.persistence.*;

@Entity
@Table(name = "ubicacion_inventario")
public class UbicacionInventario {
    public enum Tipo { ALMACEN_GENERAL, ALMACEN, SUCURSAL }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 20)
    private String codigo;
    @Column(nullable = false, length = 120)
    private String nombre;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private Tipo tipo;
    @Column(length = 250)
    private String direccion;
    @Column(length = 20)
    private String telefono;
    @Column(nullable = false)
    private Boolean activo = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public Tipo getTipo() { return tipo; }
    public void setTipo(Tipo tipo) { this.tipo = tipo; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }
}
