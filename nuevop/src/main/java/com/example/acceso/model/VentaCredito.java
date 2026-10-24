package com.example.acceso.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "venta_credito")
public class VentaCredito {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @OneToOne
    @JoinColumn(name = "venta_id")
    private Venta venta;
    
    private Double pagoInicial;
    private String metodoPagoInicial;
    private Integer numeroCuotas;
    private String intervaloPago; // "SEMANAL", "QUINCENAL", "MENSUAL"
    private Double montoPorCuota;
    private Double deudaRestante;
    private String estado; // "ACTIVO", "PAGADO", "VENCIDO"

    public VentaCredito() {}

    // Getters y Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Venta getVenta() { return venta; }
    public void setVenta(Venta venta) { this.venta = venta; }
    public Double getPagoInicial() { return pagoInicial; }
    public void setPagoInicial(Double pagoInicial) { this.pagoInicial = pagoInicial; }
    public String getMetodoPagoInicial() { return metodoPagoInicial; }
    public void setMetodoPagoInicial(String metodoPagoInicial) { this.metodoPagoInicial = metodoPagoInicial; }
    public Integer getNumeroCuotas() { return numeroCuotas; }
    public void setNumeroCuotas(Integer numeroCuotas) { this.numeroCuotas = numeroCuotas; }
    public String getIntervaloPago() { return intervaloPago; }
    public void setIntervaloPago(String intervaloPago) { this.intervaloPago = intervaloPago; }
    public Double getMontoPorCuota() { return montoPorCuota; }
    public void setMontoPorCuota(Double montoPorCuota) { this.montoPorCuota = montoPorCuota; }
    public Double getDeudaRestante() { return deudaRestante; }
    public void setDeudaRestante(Double deudaRestante) { this.deudaRestante = deudaRestante; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
