package com.example.acceso.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "notas_credito", uniqueConstraints = @UniqueConstraint(columnNames = "venta_id"))
public class NotaCredito {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 20)
    private String numero;
    @OneToOne(optional = false) @JoinColumn(name = "venta_id", nullable = false)
    private Venta venta;
    @Column(name = "codigo_motivo", nullable = false, length = 2)
    private String codigoMotivo;
    @Column(nullable = false, length = 250)
    private String motivo;
    @Column(nullable = false, length = 20)
    private String alcance;
    @Column(nullable = false)
    private Double total;
    @Column(nullable = false, length = 30)
    private String estadoSunat = "PENDIENTE_CONFIGURACION";
    @Column(nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();
    @ManyToOne(optional = false) @JoinColumn(name = "usuario_id")
    private Usuario usuario;
    @OneToMany(mappedBy = "notaCredito", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<NotaCreditoDetalle> detalles = new ArrayList<>();

    public Long getId() { return id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public Venta getVenta() { return venta; }
    public void setVenta(Venta venta) { this.venta = venta; }
    public String getCodigoMotivo() { return codigoMotivo; }
    public void setCodigoMotivo(String codigoMotivo) { this.codigoMotivo = codigoMotivo; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public String getAlcance() { return alcance; }
    public void setAlcance(String alcance) { this.alcance = alcance; }
    public Double getTotal() { return total; }
    public void setTotal(Double total) { this.total = total; }
    public String getEstadoSunat() { return estadoSunat; }
    public void setEstadoSunat(String estadoSunat) { this.estadoSunat = estadoSunat; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public List<NotaCreditoDetalle> getDetalles() { return detalles; }
    public void setDetalles(List<NotaCreditoDetalle> detalles) { this.detalles = detalles; }
}
