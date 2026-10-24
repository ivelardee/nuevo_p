package com.example.acceso.model;

import jakarta.persistence.*;

@Entity
@Table(name = "inventario_ubicacion", uniqueConstraints = @UniqueConstraint(columnNames = {"producto_id", "ubicacion_id"}))
public class InventarioUbicacion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;
    @ManyToOne(optional = false) @JoinColumn(name = "ubicacion_id", nullable = false)
    private UbicacionInventario ubicacion;
    @Column(nullable = false)
    private Integer stock = 0;
    @Column(name = "stock_minimo", nullable = false)
    private Integer stockMinimo = 10;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Producto getProducto() { return producto; }
    public void setProducto(Producto producto) { this.producto = producto; }
    public UbicacionInventario getUbicacion() { return ubicacion; }
    public void setUbicacion(UbicacionInventario ubicacion) { this.ubicacion = ubicacion; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
    public Integer getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(Integer stockMinimo) { this.stockMinimo = stockMinimo; }
}
