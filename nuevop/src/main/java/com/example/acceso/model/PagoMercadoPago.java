package com.example.acceso.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "pagos_mercadopago_prueba", indexes = @Index(name="idx_mp_pedido", columnList="pedido_id"))
public class PagoMercadoPago {
    @Column(nullable=false,columnDefinition="boolean default false") public boolean produccion=false;
    @Id @Column(length=36) public String id;
    @ManyToOne(optional=false) @JoinColumn(name="pedido_id",nullable=false) public Pedido pedido;
    @Column(nullable=false,precision=14,scale=2) public BigDecimal importe;
    @Column(nullable=false,length=20) public String estado="CREADO";
    @Column(length=80,unique=true) public String ordenId;
    @Column(length=40) public String vendedorId;
    @Column(length=80) public String detalle;
    // Solo tokens de Mercado Pago; nunca PAN, CVV ni OTP. Se borra al obtener una orden.
    @Column(columnDefinition="TEXT") public String solicitud;
    @Column(nullable=false) public Instant creado=Instant.now();
    public Instant actualizado=Instant.now();
    public Instant siguienteConsulta;
}
