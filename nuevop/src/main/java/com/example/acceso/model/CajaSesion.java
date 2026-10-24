package com.example.acceso.model;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.math.BigDecimal;
@Entity
@Table(name="caja_sesion")
public class CajaSesion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    public Long getId() { return id; }
    public void setId(Long value) { id=value; }
    @ManyToOne(optional = false)
    private UbicacionInventario tienda;
    public UbicacionInventario getTienda() { return tienda; }
    public void setTienda(UbicacionInventario value) { tienda=value; }
    @ManyToOne(optional = false)
    private Usuario cajero;
    public Usuario getCajero() { return cajero; }
    public void setCajero(Usuario value) { cajero=value; }
    @ManyToOne(optional = false)
    private Usuario operador;
    public Usuario getOperador() { return operador; }
    public void setOperador(Usuario value) { operador=value; }
    @Column(nullable = false)
    private LocalDate fecha;
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate value) { fecha=value; }
    @Column(nullable = false, length = 2)
    private String turno;
    public String getTurno() { return turno; }
    public void setTurno(String value) { turno=value; }
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montoInicial;
    public BigDecimal getMontoInicial() { return montoInicial; }
    public void setMontoInicial(BigDecimal value) { montoInicial=value; }
    @Column(nullable = false)
    private Boolean abierta;
    public Boolean getAbierta() { return abierta; }
    public void setAbierta(Boolean value) { abierta=value; }
}
