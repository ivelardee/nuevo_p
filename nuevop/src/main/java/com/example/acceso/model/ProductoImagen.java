package com.example.acceso.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;

@Entity
@Table(name = "producto_imagenes")
public class ProductoImagen {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "producto_id", nullable = false)
    @JsonBackReference // Evita bucles infinitos de serialización JSON con Producto
    private Producto producto;

    @Column(name = "ruta_imagen", nullable = false)
    private String rutaImagen;

    @Column(name = "es_principal")
    private Boolean esPrincipal = false;


    public ProductoImagen() {}

    public ProductoImagen(Producto producto, String rutaImagen, Boolean esPrincipal) {
        this.producto = producto;
        this.rutaImagen = rutaImagen;
        this.esPrincipal = esPrincipal;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Producto getProducto() { return producto; }
    public void setProducto(Producto producto) { this.producto = producto; }

    public String getRutaImagen() { return rutaImagen; }
    public void setRutaImagen(String rutaImagen) { this.rutaImagen = rutaImagen; }

    public Boolean getEsPrincipal() { return esPrincipal; }
    public void setEsPrincipal(Boolean esPrincipal) { this.esPrincipal = esPrincipal; }
}
