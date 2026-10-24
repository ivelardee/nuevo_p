package com.example.acceso.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "transferencia_inventario")
public class TransferenciaInventario {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "origen_id")
    private UbicacionInventario origen;
    @ManyToOne(optional = false) @JoinColumn(name = "destino_id")
    private UbicacionInventario destino;
    @ManyToOne(optional = false) @JoinColumn(name = "producto_id")
    private Producto producto;
    @Column(nullable = false)
    private Integer cantidad;
    @Column(nullable = false, length = 20)
    private String estado = "RECIBIDA";
    @Column(length = 500)
    private String observacion;
    @ManyToOne @JoinColumn(name = "usuario_id")
    private Usuario usuario;
    @Column(nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    public Long getId() { return id; }
    public UbicacionInventario getOrigen() { return origen; }
    public void setOrigen(UbicacionInventario origen) { this.origen = origen; }
    public UbicacionInventario getDestino() { return destino; }
    public void setDestino(UbicacionInventario destino) { this.destino = destino; }
    public Producto getProducto() { return producto; }
    public void setProducto(Producto producto) { this.producto = producto; }
    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getObservacion() { return observacion; }
    public void setObservacion(String observacion) { this.observacion = observacion; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
}
