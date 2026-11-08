package com.example.acceso.dto;

public class CompraDetalleDTO {
    @jakarta.validation.constraints.Size(max=80)
    private String lote;
    private java.time.LocalDate fechaVencimiento;
    public String getLote() { return lote; }
    public void setLote(String v) { lote=v; }
    public java.time.LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(java.time.LocalDate v) { fechaVencimiento=v; }

    @jakarta.validation.constraints.NotNull @jakarta.validation.constraints.Positive
    private Long productoId;
    @jakarta.validation.constraints.NotNull @jakarta.validation.constraints.Positive
    private Integer cantidad;
    @jakarta.validation.constraints.NotNull @jakarta.validation.constraints.DecimalMin("0.0")
    private Double costoUnitario;

    public Long getProductoId() { return productoId; }
    public void setProductoId(Long productoId) { this.productoId = productoId; }
    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
    public Double getCostoUnitario() { return costoUnitario; }
    public void setCostoUnitario(Double costoUnitario) { this.costoUnitario = costoUnitario; }
}
