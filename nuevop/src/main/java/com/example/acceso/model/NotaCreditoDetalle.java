package com.example.acceso.model;

import jakarta.persistence.*;

@Entity
@Table(name = "nota_credito_detalles")
public class NotaCreditoDetalle {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "nota_credito_id")
    private NotaCredito notaCredito;
    @ManyToOne(optional = false) @JoinColumn(name = "producto_id")
    private Producto producto;
    @Column(nullable = false)
    private Integer cantidad;
    @Column(name = "precio_unitario", nullable = false)
    private Double precioUnitario;
    @Column(nullable = false, length = 20)
    private String destino;

    public Long getId() { return id; }
    public NotaCredito getNotaCredito() { return notaCredito; }
    public void setNotaCredito(NotaCredito notaCredito) { this.notaCredito = notaCredito; }
    public Producto getProducto() { return producto; }
    public void setProducto(Producto producto) { this.producto = producto; }
    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
    public Double getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(Double precioUnitario) { this.precioUnitario = precioUnitario; }
    public String getDestino() { return destino; }
    public void setDestino(String destino) { this.destino = destino; }
}
