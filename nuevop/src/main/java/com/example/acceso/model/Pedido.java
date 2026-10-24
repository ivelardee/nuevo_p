package com.example.acceso.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pedidos")
public class Pedido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "venta_id")
    private Venta venta;

    @Column(name = "tipo_entrega", length = 20, nullable = false)
    private String tipoEntrega;

    @Column(name = "metodo_pago", length = 30)
    private String metodoPago = "EFECTIVO";

    @Column(name = "direccion_entrega", length = 250)
    private String direccionEntrega;

    @Column(name = "estado", length = 30, nullable = false)
    private String estado = "PENDIENTE";

    @Column(name = "subtotal")
    private Double subtotal = 0.0;

    @Column(name = "total")
    private Double total = 0.0;

    @Column(name = "fecha")
    private LocalDate fecha = LocalDate.now();

    @Column(name = "hora")
    private String hora = LocalTime.now().withNano(0).toString();

    @Column(name = "nota", columnDefinition = "TEXT")
    private String nota;

    @Column(name = "codigo_operacion", length = 60)
    private String codigoOperacion;

    @Column(name = "captura_pago", length = 250)
    private String capturaPago;

    @Column(name = "estado_pago", length = 30)
    private String estadoPago = "PENDIENTE";

    @Column(name = "fecha_verificacion_pago")
    private LocalDate fechaVerificacionPago;

    @Column(name = "notificado_listo")
    private Boolean notificadoListo = false;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<PedidoDetalle> detalles = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public Venta getVenta() { return venta; }
    public void setVenta(Venta venta) { this.venta = venta; }
    public String getTipoEntrega() { return tipoEntrega; }
    public void setTipoEntrega(String tipoEntrega) { this.tipoEntrega = tipoEntrega; }
    public String getMetodoPago() { return metodoPago; }
    public String getMetodoPagoNombre() {
        return "MERCADOPAGO".equals(metodoPago) || "MERCADOPAGO_PRUEBA".equals(metodoPago) ? "Mercado Pago" : metodoPago;
    }
    public String getEstadoPagoNombre() {
        if (estadoPago == null) return "PENDIENTE";
        return switch (estadoPago) {
            case "PRUEBA_APROBADA" -> "VERIFICADO";
            case "PRUEBA_RECHAZADA" -> "RECHAZADO";
            default -> estadoPago.replace("PRUEBA_", "");
        };
    }
    public void setMetodoPago(String metodoPago) { this.metodoPago = metodoPago; }
    public String getDireccionEntrega() { return direccionEntrega; }
    public void setDireccionEntrega(String direccionEntrega) { this.direccionEntrega = direccionEntrega; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public Double getSubtotal() { return subtotal; }
    public void setSubtotal(Double subtotal) { this.subtotal = subtotal; }
    public Double getTotal() { return total; }
    public void setTotal(Double total) { this.total = total; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public String getHora() { return hora; }
    public void setHora(String hora) { this.hora = hora; }
    public String getNota() { return nota; }
    public void setNota(String nota) { this.nota = nota; }
    public String getCodigoOperacion() { return codigoOperacion; }
    public void setCodigoOperacion(String codigoOperacion) { this.codigoOperacion = codigoOperacion; }
    public String getCapturaPago() { return capturaPago; }
    public void setCapturaPago(String capturaPago) { this.capturaPago = capturaPago; }
    public String getEstadoPago() { return estadoPago; }
    public void setEstadoPago(String estadoPago) { this.estadoPago = estadoPago; }
    public LocalDate getFechaVerificacionPago() { return fechaVerificacionPago; }
    public void setFechaVerificacionPago(LocalDate fechaVerificacionPago) { this.fechaVerificacionPago = fechaVerificacionPago; }
    public Boolean getNotificadoListo() { return notificadoListo; }
    public void setNotificadoListo(Boolean notificadoListo) { this.notificadoListo = notificadoListo; }
    public List<PedidoDetalle> getDetalles() { return detalles; }
    public void setDetalles(List<PedidoDetalle> detalles) { this.detalles = detalles; }
}
