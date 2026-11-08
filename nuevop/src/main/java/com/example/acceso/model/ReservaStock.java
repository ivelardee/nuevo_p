package com.example.acceso.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="reserva_stock",uniqueConstraints=@UniqueConstraint(columnNames={"pedido_id","producto_id"}))
public class ReservaStock {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="pedido_id") public Pedido pedido;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="producto_id") public Producto producto;
 @Column(nullable=false) public int cantidad;
 @Column(nullable=false) public boolean activa=true;
 @Column(nullable=false) public boolean retenida=false;
 @Column(nullable=false) public Instant hasta;
}
