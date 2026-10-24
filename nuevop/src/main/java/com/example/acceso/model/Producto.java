package com.example.acceso.model;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "producto")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Identificador compatible con controladores y servicios

    @Column(unique = true, length = 64)
    private String codigoBarras;
    public String getCodigoBarras() { return codigoBarras; }
    public void setCodigoBarras(String v) { codigoBarras = v == null || v.isBlank() ? null : v.trim(); }
    private String nombre;
    private Integer unidadMaster;
    public Integer getUnidadMaster() { return unidadMaster; }
    public void setUnidadMaster(Integer v) { unidadMaster=v; }
    private String marca;
    private String unidadMedida;
    private Double costoFicha;
    private Integer ofertaCantidad;
    private Double ofertaPrecio;
    public Integer getOfertaCantidad() { return ofertaCantidad; }
    public void setOfertaCantidad(Integer v) { ofertaCantidad=v; }
    public Double getOfertaPrecio() { return ofertaPrecio; }
    public void setOfertaPrecio(Double v) { ofertaPrecio=v; }
    public String getMarca() { return marca; }
    public void setMarca(String v) { marca=v; }
    public String getUnidadMedida() { return unidadMedida; }
    public void setUnidadMedida(String v) { unidadMedida=v; }
    public Double getCostoFicha() { return costoFicha; }
    public void setCostoFicha(Double v) { costoFicha=v; }
    private Double precio;
    private Integer stock;
    private Integer stockMinimo = 10; // Nivel mínimo de stock para alerta
    
    @Column(columnDefinition = "TEXT")
    private String descripcion; // Descripción para el modal técnico

    @Column(name = "estado", nullable = false)
    private Integer estado = 1; // 1=activo, 0=inactivo, 2=eliminado

    @ManyToOne
    @JoinColumn(name = "id_categoria")
    private Categoria categoria;

    @ManyToOne
    @JoinColumn(name = "proveedor_id")
    private Proveedor proveedor;

    // Relación bidireccional con ProductoImagen
    @OneToMany(mappedBy = "producto", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    @JsonManagedReference // Evita bucles infinitos en la serialización JSON del modal
    private List<ProductoImagen> imagenes = new ArrayList<>();

    @Transient private Double precioPromocional;
    @Transient private Double porcentajePromocion;
    @Transient private String nombrePromocion;

    // Constructor que inicializa objetos para prevenir NullPointerExceptions en Thymeleaf
    public Producto() {
        this.categoria = new Categoria();
        this.proveedor = new Proveedor();
    }

    // --- Método robusto para renderizar la imagen de portada de forma segura ---
    public String getImagenPrincipal() {
        try {
            // Evaluamos si la lista de imágenes está disponible y cargada
            if (imagenes != null && !imagenes.isEmpty()) {
                for (ProductoImagen img : imagenes) {
                    if (img.getEsPrincipal() != null && img.getEsPrincipal()) {
                        return img.getRutaImagen();
                    }
                }
                // Si ninguna está marcada como principal, retornamos la primera
                return imagenes.get(0).getRutaImagen();
            }
        } catch (Exception e) {
            // Captura de forma segura la excepción "LazyInitializationException" fuera de sesión de Hibernate
            System.out.println("Aviso: Carga de imágenes perezosa (Lazy) omitida de forma segura para el producto ID: " + this.id);
        }
        // Retorna la imagen por defecto si la lista no está inicializada o está vacía
        return "/imagenes/productos/default.png";
    }

    // --- Getters y Setters ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public Double getPrecio() { return precio; }
    public void setPrecio(Double precio) { this.precio = precio; }

    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }

    public Integer getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(Integer stockMinimo) { this.stockMinimo = stockMinimo; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public Integer getEstado() { return estado; }
    public void setEstado(Integer estado) { this.estado = estado; }

    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }

    public Proveedor getProveedor() { return proveedor; }
    public void setProveedor(Proveedor proveedor) { this.proveedor = proveedor; }

    public List<ProductoImagen> getImagenes() { return imagenes; }
    public void setImagenes(List<ProductoImagen> imagenes) { this.imagenes = imagenes; }
    public Double getPrecioPromocional() { return precioPromocional; }
    public void setPrecioPromocional(Double precioPromocional) { this.precioPromocional = precioPromocional; }
    public Double getPorcentajePromocion() { return porcentajePromocion; }
    public void setPorcentajePromocion(Double porcentajePromocion) { this.porcentajePromocion = porcentajePromocion; }
    public String getNombrePromocion() { return nombrePromocion; }
    public void setNombrePromocion(String nombrePromocion) { this.nombrePromocion = nombrePromocion; }
}
