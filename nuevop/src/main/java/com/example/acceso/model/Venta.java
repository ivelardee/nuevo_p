package com.example.acceso.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ventas")
public class Venta {
    private Boolean stockSucursal = false;
    public Boolean getStockSucursal() { return stockSucursal; }
    public void setStockSucursal(Boolean v) { stockSucursal=v; }

    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne @JoinColumn(name="caja_sesion_id")
    private CajaSesion cajaSesion;
    @ManyToOne @JoinColumn(name="vendedor_id")
    private Usuario vendedor;
    public CajaSesion getCajaSesion() { return cajaSesion; }
    public void setCajaSesion(CajaSesion c) { cajaSesion=c; }
    public Usuario getVendedor() { return vendedor; }
    public void setVendedor(Usuario v) { vendedor=v; }
    // Usuario que registra la operación (auditoría)
    // Relación con el usuario/vendedor
    @ManyToOne
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    // Relación con la serie de comprobante
    @ManyToOne
    @JoinColumn(name = "serie_comprobante_id")
    private SerieComprobante serieComprobante;

    // Número de documento generado
    @Column(name = "numero_documento", length = 50)
    private String numeroDocumento;

    // Datos del cliente
    @Column(name = "documento_cliente")
    private String documentoCliente;

    @Column(name = "nombre_cliente")
    private String nombreCliente;

    // Datos de la venta
    @Column(name = "tipo_comprobante")
    private String tipoComprobante;

    @Column(name = "forma_pago")
    private String formaPago;

    @Column(name = "metodo_pago")
    private String metodoPago;

    @Column(name = "monto_recibido")
    private Double montoRecibido;

    @Column(name = "vuelto")
    private Double vuelto;

    @Column(name = "total")
    private Double total;

    @Column(name = "subtotal")
    private Double subtotal;

    @Column(name = "descuento")
    private Double descuento = 0.0;

    @Column(name = "tipo_descuento", length = 20)
    private String tipoDescuento = "NINGUNO";

    @Column(name = "deuda")
    private Double deuda = 0.0;

    // Fechas
    @Column(name = "fecha")
    private LocalDate fecha;

    @Column(name = "hora")
    private String hora;

    // Estado de la venta
    @Column(name = "estado")
    private String estado = "COMPLETADA";

    @Column(name = "nota", columnDefinition = "TEXT")
    private String nota;

    @Column(name = "cotizacion_id")
    private Long cotizacionId;

    // Campos legacy (para compatibilidad)
    @ManyToOne
    @JoinColumn(name = "producto_id")
    private Producto producto;

    private Integer cantidad;

    @Column(name = "precio_venta")
    private Double precioVenta;

    // ========== RELACIÓN CON DETALLES (NUEVO) ==========
    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<VentaDetalle> detalles = new ArrayList<>();

    @OneToMany(mappedBy="venta", cascade=CascadeType.ALL, orphanRemoval=true)
    private List<VentaPago> pagos = new ArrayList<>();
    public List<VentaPago> getPagos() { return pagos; }

    // ========== CONSTRUCTORES ==========
    
    public Venta() {}

    public Venta(Usuario usuario, SerieComprobante serieComprobante, String numeroDocumento, 
                 String documentoCliente, String nombreCliente, String formaPago, 
                 Double total, LocalDate fecha, String hora) {
        this.usuario = usuario;
        this.serieComprobante = serieComprobante;
        this.numeroDocumento = numeroDocumento;
        this.documentoCliente = documentoCliente;
        this.nombreCliente = nombreCliente;
        this.formaPago = formaPago;
        this.total = total;
        this.fecha = fecha;
        this.hora = hora;
        this.estado = "COMPLETADA";
        this.deuda = "CREDITO".equals(formaPago) ? total : 0.0;
    }

    // ========== GETTERS Y SETTERS ==========
    
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public SerieComprobante getSerieComprobante() {
        return serieComprobante;
    }

    public void setSerieComprobante(SerieComprobante serieComprobante) {
        this.serieComprobante = serieComprobante;
    }

    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    public void setNumeroDocumento(String numeroDocumento) {
        this.numeroDocumento = numeroDocumento;
    }

    public String getDocumentoCliente() {
        return documentoCliente;
    }

    public void setDocumentoCliente(String documentoCliente) {
        this.documentoCliente = documentoCliente;
    }

    public String getNombreCliente() {
        return nombreCliente;
    }

    public void setNombreCliente(String nombreCliente) {
        this.nombreCliente = nombreCliente;
    }

    public String getTipoComprobante() {
        return tipoComprobante;
    }

    public void setTipoComprobante(String tipoComprobante) {
        this.tipoComprobante = tipoComprobante;
    }

    public String getFormaPago() {
        return formaPago;
    }

    public void setFormaPago(String formaPago) {
        this.formaPago = formaPago;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(String metodoPago) {
        this.metodoPago = metodoPago;
    }

    public Double getMontoRecibido() { return montoRecibido; }
    public void setMontoRecibido(Double montoRecibido) { this.montoRecibido = montoRecibido; }
    public Double getVuelto() { return vuelto; }
    public void setVuelto(Double vuelto) { this.vuelto = vuelto; }

    public Double getTotal() {
        return total;
    }

    public void setTotal(Double total) {
        this.total = total;
    }

    public Double getSubtotal() { return subtotal; }
    public void setSubtotal(Double subtotal) { this.subtotal = subtotal; }
    public Double getDescuento() { return descuento; }
    public void setDescuento(Double descuento) { this.descuento = descuento; }
    public String getTipoDescuento() { return tipoDescuento; }
    public void setTipoDescuento(String tipoDescuento) { this.tipoDescuento = tipoDescuento; }

    public Double getDeuda() {
        return deuda;
    }

    public void setDeuda(Double deuda) {
        this.deuda = deuda;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public String getHora() {
        return hora;
    }

    public void setHora(String hora) {
        this.hora = hora;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getNota() { return nota; }
    public void setNota(String nota) { this.nota = nota; }
    public Long getCotizacionId() { return cotizacionId; }
    public void setCotizacionId(Long cotizacionId) { this.cotizacionId = cotizacionId; }

    // ========== MÉTODOS LEGACY ==========
    
    public Producto getProducto() {
        return producto;
    }

    public void setProducto(Producto producto) {
        this.producto = producto;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public Double getPrecioVenta() {
        return precioVenta;
    }

    public void setPrecioVenta(Double precioVenta) {
        this.precioVenta = precioVenta;
    }

    // ========== NUEVOS GETTERS Y SETTERS PARA DETALLES ==========
    
    public List<VentaDetalle> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<VentaDetalle> detalles) {
        this.detalles = detalles;
    }

    // ========== MÉTODOS UTILITARIOS ==========
    
    public boolean isCredito() {
        return "CREDITO".equalsIgnoreCase(formaPago);
    }

    public boolean isPagada() {
        return deuda == null || deuda <= 0;
    }

    @Override
    public String toString() {
        return "Venta{" +
                "id=" + id +
                ", numeroDocumento='" + numeroDocumento + '\'' +
                ", nombreCliente='" + nombreCliente + '\'' +
                ", total=" + total +
                ", formaPago='" + formaPago + '\'' +
                ", estado='" + estado + '\'' +
                '}';
    }
}
