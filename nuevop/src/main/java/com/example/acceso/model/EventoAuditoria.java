package com.example.acceso.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
@Entity @Table(name="evento_auditoria")
public class EventoAuditoria {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(length=45) private String ip;
 public String getIp(){return ip;} public void setIp(String v){ip=v;}
 public Long getId(){return id;}
  private Long usuarioId;
 public Long getUsuarioId(){return usuarioId;} public void setUsuarioId(Long v){usuarioId=v;}
 @Column(length=150) private String usuario;
 public String getUsuario(){return usuario;} public void setUsuario(String v){usuario=v;}
 @Column(nullable=false,length=80) private String accion;
 public String getAccion(){return accion;} public void setAccion(String v){accion=v;}
 @Column(nullable=false,length=250) private String recurso;
 public String getRecurso(){return recurso;} public void setRecurso(String v){recurso=v;}
 @Column(columnDefinition="TEXT") private String anterior;
 public String getAnterior(){return anterior;} public void setAnterior(String v){anterior=v;}
 @Column(columnDefinition="TEXT") private String posterior;
 public String getPosterior(){return posterior;} public void setPosterior(String v){posterior=v;}
 @Column(nullable=false) private LocalDateTime fecha = LocalDateTime.now();
 public LocalDateTime getFecha(){return fecha;} public void setFecha(LocalDateTime v){fecha=v;}
}
