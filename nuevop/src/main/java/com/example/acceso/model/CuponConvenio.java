package com.example.acceso.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "cupones_convenio")
public class CuponConvenio {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true, length=60) private String codigo;
    @Column(nullable=false, length=120) private String convenio;
    @Column(nullable=false) private Double porcentaje = 0.0;
    @Column(name="productos_ids", nullable=false, length=1000) private String productosIds = "";
    @Column(name="fecha_inicio", nullable=false) private LocalDate fechaInicio;
    @Column(name="fecha_fin", nullable=false) private LocalDate fechaFin;
    @Column(name="usos_maximos") private Integer usosMaximos;
    @Column(name="usos_actuales", nullable=false) private Integer usosActuales = 0;
    @Column(nullable=false) private Boolean activo = true;
    public Long getId(){return id;} public String getCodigo(){return codigo;} public void setCodigo(String v){codigo=v;}
    public String getConvenio(){return convenio;} public void setConvenio(String v){convenio=v;}
    public Double getPorcentaje(){return porcentaje;} public void setPorcentaje(Double v){porcentaje=v;}
    public String getProductosIds(){return productosIds;} public void setProductosIds(String v){productosIds=v;}
    public LocalDate getFechaInicio(){return fechaInicio;} public void setFechaInicio(LocalDate v){fechaInicio=v;}
    public LocalDate getFechaFin(){return fechaFin;} public void setFechaFin(LocalDate v){fechaFin=v;}
    public Integer getUsosMaximos(){return usosMaximos;} public void setUsosMaximos(Integer v){usosMaximos=v;}
    public Integer getUsosActuales(){return usosActuales;} public void setUsosActuales(Integer v){usosActuales=v;}
    public Boolean getActivo(){return activo;} public void setActivo(Boolean v){activo=v;}
}
