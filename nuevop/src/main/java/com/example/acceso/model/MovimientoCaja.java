package com.example.acceso.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
@Entity @Table(name="movimiento_caja")
public class MovimientoCaja {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 public Long getId(){return id;}
 @ManyToOne(optional=false) private CajaSesion caja;
 public CajaSesion getCaja(){return caja;} public void setCaja(CajaSesion v){caja=v;}
 @ManyToOne(optional=false) private Usuario usuario;
 public Usuario getUsuario(){return usuario;} public void setUsuario(Usuario v){usuario=v;}
 @Column(nullable=false,length=10) private String tipo;
 public String getTipo(){return tipo;} public void setTipo(String v){tipo=v;}
 @Column(nullable=false,precision=12,scale=2) private BigDecimal monto;
 public BigDecimal getMonto(){return monto;} public void setMonto(BigDecimal v){monto=v;}
 @Column(nullable=false,length=250) private String motivo;
 public String getMotivo(){return motivo;} public void setMotivo(String v){motivo=v;}
 @Column(nullable=false) private LocalDateTime fecha = LocalDateTime.now();
 public LocalDateTime getFecha(){return fecha;} public void setFecha(LocalDateTime v){fecha=v;}
}
