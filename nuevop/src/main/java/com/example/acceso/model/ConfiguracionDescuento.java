package com.example.acceso.model;

import jakarta.persistence.*;

@Entity
@Table(name = "configuracion_descuento")
public class ConfiguracionDescuento {
    @Id
    private Long id = 1L;

    @Column(name = "clave_hash", nullable = false, length = 100)
    private String claveHash;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getClaveHash() { return claveHash; }
    public void setClaveHash(String claveHash) { this.claveHash = claveHash; }
}
