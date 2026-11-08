package com.example.acceso.model;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
@Entity @Table(name="venta_pagos")
public class VentaPago {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false) @JoinColumn(name="venta_id") @JsonIgnore private Venta venta;
 @Column(nullable=false,length=20) private String metodo;
 @Column(nullable=false,precision=12,scale=2) private BigDecimal monto;
 @Column(precision=12,scale=2) private BigDecimal recibido;
 @Column(length=100) private String referencia;
 public Long getId(){return id;}
 public Venta getVenta(){return venta;} public void setVenta(Venta v){venta=v;}
 public String getMetodo(){return metodo;} public void setMetodo(String v){metodo=v;}
 public BigDecimal getMonto(){return monto;} public void setMonto(BigDecimal v){monto=v;}
 public BigDecimal getRecibido(){return recibido;} public void setRecibido(BigDecimal v){recibido=v;}
 public String getReferencia(){return referencia;} public void setReferencia(String v){referencia=v;}
}
