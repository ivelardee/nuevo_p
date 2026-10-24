package com.example.acceso.model;

import jakarta.persistence.*;

@Entity
@Table(name = "serie_comprobante")
public class SerieComprobante {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String nombre;
    private String codigo;
    private Integer correlativoActual;
    private Boolean activo;

    public SerieComprobante() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public Integer getCorrelativoActual() { return correlativoActual; }
    public void setCorrelativoActual(Integer correlativoActual) { this.correlativoActual = correlativoActual; }
    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }
}