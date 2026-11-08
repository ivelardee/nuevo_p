package com.example.acceso.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="movimiento_lote")
public class MovimientoLote {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(optional=false) public LoteStock lote;
 @ManyToOne public Venta venta;
 @Column(nullable=false,length=30) public String tipo;
 @Column(nullable=false) public int cantidad;
 @Column(nullable=false) public int devuelto=0;
 @Column(nullable=false) public LocalDateTime fecha=LocalDateTime.now();
}
