package com.example.acceso.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "perfiles")
public class Perfil {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;

    @Column(name = "activo", nullable = false)
    private Boolean activo = true;

    @Column(nullable = false)
    private Integer estado = 1;

    @Column(name = "es_super_admin")
private Boolean esSuperAdmin = false;

    // CORRECCIÓN: EAGER asegura que los permisos se carguen junto con el perfil
    // Inicializar como ArrayList para evitar null
    @OneToMany(mappedBy = "perfil", fetch = FetchType.EAGER)
    private List<Permiso> permisos = new ArrayList<>();

    // Getters y Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }
    public Integer getEstado() { return estado; }
    public void setEstado(Integer estado) { this.estado = estado; }

    public Boolean getEsSuperAdmin() { return esSuperAdmin; }
public void setEsSuperAdmin(Boolean esSuperAdmin) { this.esSuperAdmin = esSuperAdmin; }

    public List<Permiso> getPermisos() { return permisos != null ? permisos : new ArrayList<>(); }
    public void setPermisos(List<Permiso> permisos) { this.permisos = permisos != null ? permisos : new ArrayList<>(); }

}
