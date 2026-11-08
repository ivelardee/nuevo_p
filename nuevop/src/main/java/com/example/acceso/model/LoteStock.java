package com.example.acceso.model;
import jakarta.persistence.*;
import java.time.LocalDate;
// lote_stock conserva el historial anterior, que no identifica una ubicacion.
// El control opcional por sede usa su propia tabla y requiere conciliacion inicial.
@Entity @Table(name="lote_stock_operacion",uniqueConstraints=@UniqueConstraint(columnNames={"producto_id","ubicacion_id","codigo"}))
public class LoteStock {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false) @JoinColumn(name="producto_id") private Producto producto;
 @ManyToOne(optional=false) @JoinColumn(name="ubicacion_id") private UbicacionInventario ubicacion;
 @Column(nullable=false,length=80) private String codigo;
 @Column(nullable=false) private LocalDate vencimiento;
 @Column(nullable=false) private Integer cantidad=0;
 public Long getId(){return id;} public Producto getProducto(){return producto;} public void setProducto(Producto v){producto=v;}
 public UbicacionInventario getUbicacion(){return ubicacion;} public void setUbicacion(UbicacionInventario v){ubicacion=v;}
 public String getCodigo(){return codigo;} public void setCodigo(String v){codigo=v;}
 public LocalDate getVencimiento(){return vencimiento;} public void setVencimiento(LocalDate v){vencimiento=v;}
 public Integer getCantidad(){return cantidad;} public void setCantidad(Integer v){cantidad=v;}
}
