package com.example.acceso.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "movimiento_ubicacion")
public class MovimientoUbicacion {
    private String lote;
    private java.time.LocalDate fechaVencimiento;
    public String getLote() { return lote; }
    public void setLote(String v) { lote=v; }
    public java.time.LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(java.time.LocalDate v) { fechaVencimiento=v; }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "ubicacion_id")
    private UbicacionInventario ubicacion;
    @ManyToOne(optional = false) @JoinColumn(name = "producto_id")
    private Producto producto;
    @Column(nullable = false, length = 10)
    private String tipo;
    @Column(nullable = false, length = 30)
    private String motivo;
    @Column(nullable = false)
    private Integer cantidad;
    @Column(name = "stock_anterior", nullable = false)
    private Integer stockAnterior;
    @Column(name = "stock_posterior", nullable = false)
    private Integer stockPosterior;
    @Column(length = 60)
    private String referencia;
    @Column(length = 500)
    private String observacion;
    @ManyToOne @JoinColumn(name = "usuario_id")
    private Usuario usuario;
    @ManyToOne @JoinColumn(name="responsable_produccion_id")
    private Usuario responsableProduccion;
    public Usuario getResponsableProduccion() { return responsableProduccion; }
    public void setResponsableProduccion(Usuario u) { responsableProduccion=u; }
    @Column(nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    public Long getId() { return id; }
    public UbicacionInventario getUbicacion() { return ubicacion; }
    public void setUbicacion(UbicacionInventario ubicacion) { this.ubicacion = ubicacion; }
    public Producto getProducto() { return producto; }
    public void setProducto(Producto producto) { this.producto = producto; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
    public Integer getStockAnterior() { return stockAnterior; }
    public void setStockAnterior(Integer stockAnterior) { this.stockAnterior = stockAnterior; }
    public Integer getStockPosterior() { return stockPosterior; }
    public void setStockPosterior(Integer stockPosterior) { this.stockPosterior = stockPosterior; }
    public String getReferencia() { return referencia; }
    public void setReferencia(String referencia) { this.referencia = referencia; }
    public String getObservacion() { return observacion; }
    public void setObservacion(String observacion) { this.observacion = observacion; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
}
