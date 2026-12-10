package com.example.acceso.service;

import com.example.acceso.model.Producto;
import com.example.acceso.repository.ProductoRepository;
import com.example.acceso.util.NombreValidator;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Collection;
import java.util.stream.Collectors;

@Service
public class ProductoService {
    @org.springframework.beans.factory.annotation.Autowired(required=false) private ReservaService reservas;
    @org.springframework.beans.factory.annotation.Autowired(required=false) private InventarioService inventarioGeneral;
    @org.springframework.beans.factory.annotation.Autowired(required=false) private org.springframework.jdbc.core.JdbcTemplate jdbc;
    @org.springframework.beans.factory.annotation.Autowired(required=false) private AuditoriaService auditoria;
    @org.springframework.beans.factory.annotation.Autowired(required=false) private LoteService lotes;
    private final ProductoRepository productoRepository;

    public ProductoService(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    public List<Producto> listarTodos() {
        // Excluir productos eliminados (estado = 2)
        return productoRepository.findAll().stream()
                .filter(p -> p.getEstado() != null && p.getEstado() != 2)
                .collect(Collectors.toList());
    }

    public long contarProductosVisibles() {
        return productoRepository.countByEstadoNot(2);
    }

    @org.springframework.transaction.annotation.Transactional
    public void guardar(Producto producto) {
        boolean nuevo = producto.getId() == null;
        String antes = null;
        Integer stockAnterior = null;
        if (jdbc != null && producto.getId() != null) {
            var filas = jdbc.queryForList("select nombre, precio, stock, estado from producto where id = ? for update", producto.getId());
            if (!filas.isEmpty()) { antes = com.example.acceso.util.ActividadPresentacion.serializar(filas.getFirst()); if(filas.getFirst().get("stock") instanceof Number n)stockAnterior=n.intValue(); }
        }
        if(lotes != null && lotes.activo() && !java.util.Objects.equals(producto.getStock(),stockAnterior==null?0:stockAnterior))
            throw new IllegalArgumentException("Modifica las existencias mediante conteo por lote");
        normalizarProducto(producto);
        validarPrecio(producto);
        if(reservas!=null && producto.getId()!=null) {
            int comprometido=reservas.comprometido(producto);
            if(producto.getStock()<comprometido || comprometido>0 && !Integer.valueOf(1).equals(producto.getEstado()))
                throw new IllegalArgumentException("El producto tiene unidades reservadas. Regulariza sus pedidos antes de cambiar esas existencias o desactivarlo");
        }
        validarOferta(producto);
        if(producto.getCodigoBarras()==null) {
            if(producto.getId()!=null) productoRepository.findById(producto.getId())
                .ifPresent(existente->producto.setCodigoBarras(existente.getCodigoBarras()));
            if(producto.getCodigoBarras()==null) producto.setCodigoBarras(nuevoCodigo());
        }
        if (producto.getUnidadMaster()!=null && producto.getUnidadMaster()<1) throw new IllegalArgumentException("La unidad master debe ser una cantidad entera mayor a cero");
        if (producto.getCostoFicha()!=null && (!Double.isFinite(producto.getCostoFicha()) || producto.getCostoFicha()<0 || producto.getCostoFicha()>999999.99)) throw new IllegalArgumentException("Costo de ficha inválido");
        if ((producto.getMarca()!=null && producto.getMarca().length()>255) || (producto.getUnidadMedida()!=null && producto.getUnidadMedida().length()>255)) throw new IllegalArgumentException("Marca o unidad demasiado larga");
        if(producto.getCodigoBarras()!=null) {
            if(producto.getCodigoBarras().length()>64) throw new IllegalArgumentException("Código de barras demasiado largo");
            var otro=productoRepository.findByCodigoBarras(producto.getCodigoBarras());
            if(otro.isPresent() && !java.util.Objects.equals(otro.get().getId(),producto.getId())) throw new IllegalArgumentException("Este código de barras ya pertenece a otro producto");
        }
        productoRepository.save(producto);
        if(inventarioGeneral!=null && !java.util.Objects.equals(stockAnterior,producto.getStock()))inventarioGeneral.sincronizarGeneral(producto);
        if(auditoria!=null) auditoria.registrar(auditoria.actual(),nuevo ? "Producto creado" : Integer.valueOf(2).equals(producto.getEstado()) ? "Producto eliminado" : "Producto modificado","producto/"+producto.getId(),antes,com.example.acceso.util.ActividadPresentacion.serializar(java.util.Map.of("nombre",producto.getNombre(),"precio",producto.getPrecio(),"stock",producto.getStock(),"estado",producto.getEstado())));
    }

    public Producto buscarPorId(Long id) {
        return productoRepository.findById(id).orElse(null);
    }

    public List<Producto> buscarPorIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        return productoRepository.findAllById(ids);
    }

    public void eliminar(Long id) {
        // Nota: Este método ahora no se usa en ProductoController,
        // que marca directamente estado=2. Pero se mantiene para compatibilidad.
        Producto producto = buscarPorId(id);
        if (producto != null) {
            producto.setEstado(2); // 2 = eliminado
            if(producto.getCodigoBarras()!=null) {
            if(producto.getCodigoBarras().length()>64) throw new IllegalArgumentException("Código de barras demasiado largo");
            var otro=productoRepository.findByCodigoBarras(producto.getCodigoBarras());
            if(otro.isPresent() && !java.util.Objects.equals(otro.get().getId(),producto.getId())) throw new IllegalArgumentException("Este código de barras ya pertenece a otro producto");
        }
        productoRepository.save(producto);
        }
    }

    public void sumarStock(Long id, Integer cantidad) {
        Producto p = buscarPorId(id);
        if (p != null && cantidad != null) {
            int stockActual = p.getStock() != null ? p.getStock() : 0;
            p.setStock(com.example.acceso.util.CantidadStock.sumar(stockActual,cantidad));
            productoRepository.save(p);
        }
    }

    private void validarPrecio(Producto producto) {
        if(producto.getPrecio()==null || !Double.isFinite(producto.getPrecio()) || producto.getPrecio()<=0 || producto.getPrecio()>999999.99)
            throw new IllegalArgumentException("El precio de venta debe ser un numero valido mayor a cero y no superar 999999.99.");
    }

    public void validarProducto(Producto producto) {
        normalizarProducto(producto);
        validarPrecio(producto);
        validarOferta(producto);
        if (producto.getUnidadMaster()!=null && producto.getUnidadMaster()<1) throw new IllegalArgumentException("La unidad master debe ser una cantidad entera mayor a cero");
        if (producto.getCostoFicha()!=null && (!Double.isFinite(producto.getCostoFicha()) || producto.getCostoFicha()<0 || producto.getCostoFicha()>999999.99)) throw new IllegalArgumentException("Costo de ficha inválido");
        if ((producto.getMarca()!=null && producto.getMarca().length()>255) || (producto.getUnidadMedida()!=null && producto.getUnidadMedida().length()>255)) throw new IllegalArgumentException("Marca o unidad demasiado larga");
        producto.setNombre(NombreValidator.validarNombre(producto.getNombre(), "nombre del producto"));
        if (producto.getNombre().length() < 3 || producto.getNombre().length() > 120) {
            throw new IllegalArgumentException("El nombre debe tener entre 3 y 120 caracteres.");
        }
        if (producto.getPrecio() == null || producto.getPrecio() <= 0) {
            throw new IllegalArgumentException("El precio de venta debe ser mayor a cero.");
        }
        if (producto.getPrecio() > 999999.99) {
            throw new IllegalArgumentException("El precio de venta es demasiado alto.");
        }
        if (producto.getStock() == null || producto.getStock() < 0) {
            throw new IllegalArgumentException("El stock no puede ser negativo.");
        }
        if (producto.getStockMinimo() == null || producto.getStockMinimo() < 1) {
            throw new IllegalArgumentException("El stock minimo debe ser mayor a cero.");
        }
        if (producto.getCategoria() == null || producto.getCategoria().getId() == null) {
            throw new IllegalArgumentException("Selecciona una categoria.");
        }
        if (producto.getProveedor() == null || producto.getProveedor().getId() == null) {
            throw new IllegalArgumentException("Selecciona un proveedor.");
        }
    }

    private void normalizarProducto(Producto producto) {
        if (producto == null) {
            throw new IllegalArgumentException("Producto invalido.");
        }
        if (producto.getNombre() != null) {
            producto.setNombre(producto.getNombre().trim().replaceAll("\\s+", " "));
        }
        if (producto.getDescripcion() != null) {
            producto.setDescripcion(producto.getDescripcion().trim());
        }
        if (producto.getStock() == null) {
            producto.setStock(0);
        }
        if (producto.getStockMinimo() == null) {
            producto.setStockMinimo(10);
        }
        if (producto.getEstado() == null) {
            producto.setEstado(1);
        }
    }

    private String nuevoCodigo() {
        String codigo;
        do { codigo="NT"+java.util.UUID.randomUUID().toString().replace("-", "").substring(0,16).toUpperCase(java.util.Locale.ROOT); }
        while(productoRepository.findByCodigoBarras(codigo).isPresent());
        return codigo;
    }

    @org.springframework.transaction.annotation.Transactional
    public Producto asegurarCodigo(Long id) {
        Producto producto=productoRepository.findByIdForUpdate(id)
            .orElseThrow(()->new IllegalArgumentException("Producto no encontrado."));
        if(Integer.valueOf(2).equals(producto.getEstado())) throw new IllegalArgumentException("Producto no disponible.");
        if(producto.getCodigoBarras()==null) { producto.setCodigoBarras(nuevoCodigo());productoRepository.save(producto); }
        return producto;
    }

    private void validarOferta(Producto p) {
        if(p.getOfertaCantidad()==null && p.getOfertaPrecio()==null) return;
        if(p.getOfertaCantidad()==null || p.getOfertaCantidad()<2 || p.getOfertaPrecio()==null
                || !Double.isFinite(p.getOfertaPrecio()) || p.getOfertaPrecio()<=0 || p.getOfertaPrecio()>999999.99)
            throw new IllegalArgumentException("Completa la oferta: mínimo 2 unidades y un precio de paquete mayor a cero.");
        if(p.getPrecio()!=null && p.getOfertaPrecio()>=p.getPrecio()*p.getOfertaCantidad())
            throw new IllegalArgumentException("El precio del paquete debe ser menor que comprar las unidades por separado.");
    }

    // ========== MÉTODO PARA STOCK MÍNIMO (CORREGIDO) ==========
    
    public boolean isStockBajo(Producto p) {
        if (p == null || p.getStock() == null || p.getStockMinimo() == null) {
            return false;
        }
        return p.getStock() <= p.getStockMinimo();
    }
    
    public List<Producto> listarPorStockMinimo() {
        return productoRepository.findAll().stream()
                .filter(p -> {
                    if (p.getStock() == null) return false;
                    if (p.getStockMinimo() == null) return false;
                    if (p.getEstado() == null) return false;
                    return p.getStock() <= p.getStockMinimo() && p.getEstado() == 1;
                })
                .collect(Collectors.toList());
    }

    public List<Producto> listarActivos() {
        return productoRepository.findAll().stream()
                .filter(p -> p.getEstado() != null && p.getEstado() == 1)
                .collect(Collectors.toList());
    }
}
