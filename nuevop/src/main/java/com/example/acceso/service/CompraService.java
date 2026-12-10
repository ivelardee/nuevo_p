package com.example.acceso.service;
import com.example.acceso.dto.CompraDetalleDTO;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class CompraService {
    @org.springframework.beans.factory.annotation.Autowired private AuditoriaService auditoria;
    private final CompraRepository compraRepository;
    private final ProveedorRepository proveedorRepository;
    private final ProductoRepository productoRepository;
    private final InventarioService inventarioService;

    public CompraService(CompraRepository compraRepository, ProveedorRepository proveedorRepository,
                         ProductoRepository productoRepository, InventarioService inventarioService) {
        this.compraRepository = compraRepository;
        this.proveedorRepository = proveedorRepository;
        this.productoRepository = productoRepository;
        this.inventarioService = inventarioService;
    }

    public List<Compra> listar() {
        return compraRepository.findAllByOrderByFechaDesc();
    }

    @Transactional
    public Compra registrar(Long proveedorId, String numeroComprobante, List<CompraDetalleDTO> items, Usuario usuario) {
        if (proveedorId == null) {
            throw new IllegalArgumentException("Seleccione un proveedor.");
        }
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalArgumentException("Usuario no autenticado.");
        }
        Proveedor proveedor = proveedorRepository.findById(proveedorId)
                .orElseThrow(() -> new IllegalArgumentException("Proveedor no encontrado."));
        if (!Boolean.TRUE.equals(proveedor.getActivo())) {
            throw new IllegalArgumentException("El proveedor seleccionado esta inactivo.");
        }
        String comprobante = numeroComprobante == null ? "" : numeroComprobante.trim().toUpperCase();
        if (comprobante.isBlank() || comprobante.length() > 50) {
            throw new IllegalArgumentException("Ingrese un numero de comprobante valido.");
        }
        if (compraRepository.existsByNumeroComprobante(comprobante)) {
            throw new IllegalArgumentException("El comprobante ya fue registrado.");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Agregue al menos un producto a la compra.");
        }

        Compra compra = new Compra();
        compra.setProveedor(proveedor);
        compra.setUsuario(usuario);
        compra.setNumeroComprobante(comprobante);
        BigDecimal total = BigDecimal.ZERO;
        Set<Long> productosAgregados = new HashSet<>();
        Map<CompraDetalleDTO, Producto> productosValidados = new LinkedHashMap<>();

        for (CompraDetalleDTO item : items) {
            if (item == null) {
                throw new IllegalArgumentException("El detalle de compra es invalido.");
            }
            if (item.getProductoId() == null || !productosAgregados.add(item.getProductoId())) {
                throw new IllegalArgumentException("Cada producto debe aparecer una sola vez.");
            }
            if (item.getCantidad() == null || item.getCantidad() <= 0 || item.getCantidad() > 100000) {
                throw new IllegalArgumentException("La cantidad debe ser mayor a cero.");
            }
            if (item.getCostoUnitario() == null || !Double.isFinite(item.getCostoUnitario())
                    || item.getCostoUnitario() <= 0 || item.getCostoUnitario() > 999999.99) {
                throw new IllegalArgumentException("El costo unitario debe ser mayor a cero.");
            }
            com.example.acceso.util.IngresoValidator.validar(item.getLote(), item.getFechaVencimiento());
            Producto producto = productoRepository.findById(item.getProductoId())
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado."));
            if (producto.getEstado() == null || producto.getEstado() != 1) {
                throw new IllegalArgumentException("El producto " + producto.getNombre() + " no esta activo.");
            }
            if (producto.getProveedor() == null || !proveedorId.equals(producto.getProveedor().getId())) {
                throw new IllegalArgumentException("El producto " + producto.getNombre()
                        + " no pertenece al proveedor seleccionado.");
            }
            productosValidados.put(item, producto);
        }

        for (Map.Entry<CompraDetalleDTO, Producto> entrada : productosValidados.entrySet()) {
            CompraDetalleDTO item = entrada.getKey();
            Producto producto = entrada.getValue();
            BigDecimal subtotal = BigDecimal.valueOf(item.getCostoUnitario())
                    .multiply(BigDecimal.valueOf(item.getCantidad())).setScale(2, RoundingMode.HALF_UP);
            CompraDetalle detalle = new CompraDetalle();
            detalle.setLote(item.getLote().trim());
            detalle.setFechaVencimiento(item.getFechaVencimiento());
            detalle.setCompra(compra);
            detalle.setProducto(producto);
            detalle.setCantidad(item.getCantidad());
            detalle.setCostoUnitario(BigDecimal.valueOf(item.getCostoUnitario()).setScale(2, RoundingMode.HALF_UP).doubleValue());
            detalle.setSubtotal(subtotal.doubleValue());
            compra.getDetalles().add(detalle);
            total = total.add(subtotal);

            inventarioService.ingresarStock(producto.getId(), item.getCantidad(), usuario, item.getLote(), item.getFechaVencimiento());
        }
        compra.setTotal(total.setScale(2, RoundingMode.HALF_UP).doubleValue());
        Compra guardada=compraRepository.save(compra);
        if(auditoria!=null)auditoria.registrar(usuario,"Compra registrada","compra/"+compra.getId(),null,AuditoriaService.datos("comprobante",compra.getNumeroComprobante(),"proveedor",proveedor.getRazonSocial(),"total",compra.getTotal(),"productos",compra.getDetalles().stream().map(d->d.getProducto().getNombre()+": "+d.getCantidad()+" unidades").toList()));
        return guardada;
    }
}
