package com.example.acceso.service;
import com.example.acceso.dto.DetalleVentaDTO;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class VentaService {
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.example.acceso.service.AuditoriaService auditoria;
 @org.springframework.beans.factory.annotation.Autowired(required=false) private ReservaService reservas;

 @Autowired(required=false) private InventarioService inventarioGeneral;
 @org.springframework.beans.factory.annotation.Autowired(required=false) private LoteService lotes;


    @Autowired private InventarioUbicacionRepository stockUbicacion;
    @Autowired private MovimientoUbicacionRepository movimientosUbicacion;
    @Autowired
    private VentaRepository ventaRepository;
    
    @Autowired
    private ClienteRepository clienteRepository;
    
    @Autowired
    private ProductoRepository productoRepository;
    
    @Autowired
    private VentaDetalleRepository ventaDetalleRepository;
    
    @Autowired
    private SerieComprobanteRepository serieComprobanteRepository;

    @Autowired
    private PromocionService promocionService;

    @Autowired
    private MovimientoInventarioRepository movimientoInventarioRepository;

    /**
     * Registrar una venta completa con múltiples productos
     */
    @Transactional
    public Venta registrarVentaCompleta(Usuario usuario, Long serieComprobanteId, 
                                        String documentoCliente, String nombreCliente, 
                                        String formaPago, List<DetalleVentaDTO> detalles,
                                        String tipoDescuento, Double valorDescuento) {
        return registrarVentaCompleta(usuario, serieComprobanteId, documentoCliente, nombreCliente,
                formaPago, detalles, tipoDescuento, valorDescuento, null);
    }

    @Transactional
    public Venta registrarVentaCompleta(Usuario usuario, Long serieComprobanteId,
            String documentoCliente, String nombreCliente, String formaPago, List<DetalleVentaDTO> detalles,
            String tipoDescuento, Double valorDescuento, CajaSesion caja) {
        if (!"CONTADO".equals(formaPago)) throw new IllegalArgumentException("Solo se permiten ventas al contado");
        Map<Long, InventarioUbicacion> existencias = new LinkedHashMap<>();
        if (detalles == null || detalles.isEmpty()) {
            throw new IllegalArgumentException("No hay productos para registrar");
        }

        Map<Long, Integer> cantidadesPorProducto = new LinkedHashMap<>();
        for (DetalleVentaDTO detalle : detalles) {
            if (detalle.getProductoId() == null) {
                throw new IllegalArgumentException("Producto invalido");
            }
            if (detalle.getCantidad() == null || detalle.getCantidad() <= 0) {
                throw new IllegalArgumentException("La cantidad debe ser mayor a cero");
            }
            cantidadesPorProducto.merge(detalle.getProductoId(), detalle.getCantidad(), Math::addExact);
        }

        Map<Long, Producto> productosBloqueados = new LinkedHashMap<>();
        // Unificar líneas repetidas para aplicar la oferta a la cantidad total del producto.
        detalles = cantidadesPorProducto.entrySet().stream()
            .map(item -> new DetalleVentaDTO(item.getKey(),item.getValue(),null)).toList();
        for (Map.Entry<Long, Integer> item : new java.util.TreeMap<>(cantidadesPorProducto).entrySet()) {
            Producto producto = productoRepository.findByIdForUpdate(item.getKey())
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
            if (producto.getEstado() == null || producto.getEstado() != 1) {
                throw new IllegalArgumentException("Producto no disponible para la venta: " + producto.getNombre());
            }
            int stockDisponible = producto.getStock() != null ? producto.getStock() : 0;
            if (caja != null) {
                InventarioUbicacion inv = stockUbicacion.bloquear(producto.getId(), caja.getTienda().getId())
                        .orElseThrow(() -> new IllegalArgumentException("Sin stock en esta sucursal: " + producto.getNombre()));
                existencias.put(producto.getId(), inv);
                stockDisponible = inv.getStock() == null ? 0 : inv.getStock();
            }
            if(caja==null && reservas!=null)stockDisponible=reservas.disponible(producto);
            if (stockDisponible < item.getValue()) {
                throw new IllegalArgumentException("Stock insuficiente para: " + producto.getNombre()
                        + ". Disponible: " + stockDisponible
                        + ", solicitado: " + item.getValue());
            }
            productosBloqueados.put(item.getKey(), producto);
        }
        
        // 1. Registrar o buscar cliente
        if (documentoCliente != null && !documentoCliente.trim().isEmpty()) {
            Cliente cliente = clienteRepository.findByDocumento(documentoCliente).orElse(null);
            if (cliente == null) {
                cliente = new Cliente();
                cliente.setDocumento(documentoCliente);
                cliente.setNombre(nombreCliente != null && !nombreCliente.isEmpty() ? nombreCliente : "CLIENTE GENERAL");
                clienteRepository.save(cliente);
            } else {
                // La venta utiliza la identidad local; no modifica datos maestros del cliente.
                nombreCliente = cliente.getNombre();
            }
        }
        
        // 2. Obtener serie y generar número de documento
        SerieComprobante serie = serieComprobanteRepository.findByIdForUpdate(serieComprobanteId)
                .orElseThrow(() -> new IllegalArgumentException("Serie de comprobante no encontrada"));
        if (!SerieComprobanteService.esNotaVenta(serie)) {
            throw new IllegalArgumentException("Solo se permite emitir notas de venta.");
        }
        if (!Boolean.TRUE.equals(serie.getActivo())) {
            throw new IllegalArgumentException("La serie de comprobante no esta activa");
        }
        String numeroDocumento = generarNumeroDocumento(serie);
        
        // 3. Calcular subtotal y descuento con precios oficiales
        Double subtotal = 0.0;
        Double subtotalPromocional = 0.0;
        for (DetalleVentaDTO detalle : detalles) {
            Producto producto = productosBloqueados.get(detalle.getProductoId());
            double precio = producto.getPrecio() != null ? producto.getPrecio() : 0.0;
            subtotal += detalle.getCantidad() * precio;
            subtotalPromocional += com.example.acceso.util.PrecioCantidad.total(producto,detalle.getCantidad(),promocionService.precioPromocional(producto));
        }
        double descuentoManual = calcularDescuento(subtotalPromocional, tipoDescuento, valorDescuento);
        double total = subtotalPromocional - descuentoManual;
        double descuento = subtotal - total;
        if (total <= 0) throw new IllegalArgumentException("El total de la venta debe ser mayor a cero");
        
        // 4. Crear venta
        Venta venta = new Venta();
        venta.setUsuario(usuario);
        venta.setCajaSesion(caja);
        venta.setStockSucursal(caja!=null);
        venta.setSerieComprobante(serie);
        venta.setNumeroDocumento(numeroDocumento);
        venta.setDocumentoCliente(documentoCliente);
        venta.setNombreCliente(nombreCliente != null && !nombreCliente.isEmpty() ? nombreCliente : "CLIENTE GENERAL");
        venta.setFormaPago(formaPago);
        venta.setSubtotal(subtotal);
        venta.setDescuento(descuento);
        boolean tienePromocion = subtotalPromocional < subtotal;
        venta.setTipoDescuento(descuento > 0
                ? (tienePromocion ? (descuentoManual > 0 ? "PROMOCION_Y_MANUAL" : "PROMOCION") : normalizarTipoDescuento(tipoDescuento))
                : "NINGUNO");
        venta.setTotal(total);
        venta.setFecha(LocalDate.now());
        venta.setHora(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        venta.setEstado("COMPLETADA");
        venta.setTipoComprobante(serie.getNombre().trim().toUpperCase());
        
        if ("CREDITO".equals(formaPago)) {
            venta.setDeuda(total);
        } else {
            venta.setDeuda(0.0);
        }
        
        venta = ventaRepository.save(venta);
        
        // 5. Registrar detalles y actualizar stock
        for (DetalleVentaDTO detalle : detalles) {
            Producto producto = productosBloqueados.get(detalle.getProductoId());
            if (producto != null) {
                // Crear detalle
                VentaDetalle detalleVenta = new VentaDetalle();
                detalleVenta.setVenta(venta);
                detalleVenta.setProducto(producto);
                detalleVenta.setCantidad(detalle.getCantidad());
                double precio = producto.getPrecio();
                detalleVenta.setPrecioUnitario(precio);
                detalleVenta.setSubtotal(detalle.getCantidad() * precio);
                ventaDetalleRepository.save(detalleVenta);
                
                if(lotes!=null) lotes.salida(producto,caja==null?null:caja.getTienda(),detalle.getCantidad(),venta,"VENTA");
                // Actualizar stock
                if (caja == null) {
                    int stockAnterior = producto.getStock() != null ? producto.getStock() : 0;
                    producto.setStock(stockAnterior - detalle.getCantidad());
                    productoRepository.save(producto);
                    if(inventarioGeneral!=null)inventarioGeneral.sincronizarGeneral(producto);
                    registrarSalidaVenta(venta, producto, detalle.getCantidad(), stockAnterior, usuario);
                } else {
                    InventarioUbicacion inv = existencias.get(producto.getId());
                    int anterior = inv.getStock();
                    inv.setStock(anterior - detalle.getCantidad());
                    stockUbicacion.save(inv);
                    MovimientoUbicacion mov = new MovimientoUbicacion();
                    mov.setUbicacion(caja.getTienda()); mov.setProducto(producto);
                    mov.setTipo("SALIDA"); mov.setMotivo("VENTA"); mov.setCantidad(detalle.getCantidad());
                    mov.setStockAnterior(anterior); mov.setStockPosterior(inv.getStock());
                    mov.setUsuario(usuario); mov.setReferencia(venta.getNumeroDocumento());
                    movimientosUbicacion.save(mov);
                }
            }
        }
        
        if(auditoria!=null) auditoria.registrar(auditoria.actual(),"Venta registrada","venta/"+venta.getId(),null,"Documento="+venta.getNumeroDocumento()+" total="+venta.getTotal()+" estado="+venta.getEstado());
        return venta;
    }

    private double calcularDescuento(double subtotal, String tipo, Double valor) {
        if (valor == null || valor <= 0 || tipo == null || "NINGUNO".equalsIgnoreCase(tipo)) return 0.0;
        if (!Double.isFinite(valor)) throw new IllegalArgumentException("Valor de descuento invalido");
        String tipoNormalizado = normalizarTipoDescuento(tipo);
        if ("PORCENTAJE".equals(tipoNormalizado)) {
            if (valor > 100) throw new IllegalArgumentException("El descuento porcentual no puede superar 100%");
            return Math.round(subtotal * valor) / 100.0;
        }
        if ("MONTO".equals(tipoNormalizado)) {
            if (valor > subtotal) throw new IllegalArgumentException("El descuento no puede superar el subtotal");
            return valor;
        }
        throw new IllegalArgumentException("Tipo de descuento invalido");
    }

    private String normalizarTipoDescuento(String tipo) {
        return tipo == null ? "NINGUNO" : tipo.trim().toUpperCase();
    }
    
    /**
     * Generar número de documento automáticamente
     */
    private String generarNumeroDocumento(SerieComprobante serie) {
        if (serie == null) {
            return "N001-00000001";
        }
        
        // Buscar el máximo correlativo usado
        Integer maxCorrelativo = obtenerMaxCorrelativo(serie.getId());
        int nuevoCorrelativo = (maxCorrelativo != null ? maxCorrelativo : 0) + 1;
        
        // Actualizar el correlativo en la serie
        serie.setCorrelativoActual(nuevoCorrelativo);
        serieComprobanteRepository.save(serie);
        
        return String.format("%s-%08d", serie.getCodigo(), nuevoCorrelativo);
    }
    
    /**
     * Obtener el máximo correlativo usado para una serie
     */
    private Integer obtenerMaxCorrelativo(Long serieId) {
        List<Venta> ventas = ventaRepository.findAll();
        int max = 0;
        for (Venta venta : ventas) {
            if (venta.getSerieComprobante() != null && 
                venta.getSerieComprobante().getId().equals(serieId) &&
                venta.getNumeroDocumento() != null) {
                try {
                    String[] partes = venta.getNumeroDocumento().split("-");
                    if (partes.length == 2) {
                        int correlativo = Integer.parseInt(partes[1]);
                        if (correlativo > max) {
                            max = correlativo;
                        }
                    }
                } catch (NumberFormatException e) {
                    // Ignorar
                }
            }
        }
        return max;
    }
    
    /**
     * Listar ventas por rango de fechas
     */
    public List<Venta> listarVentas(LocalDate desde, LocalDate hasta) {
        List<Venta> ventas;
        if (desde == null && hasta == null) {
            ventas = ventaRepository.findAllByOrderByFechaDescHoraDescIdDesc();
            return ventas.stream().filter(v -> !"2".equals(v.getEstado())).toList();
        }
        if (desde == null) {
            desde = LocalDate.now().minusYears(1);
        }
        if (hasta == null) {
            hasta = LocalDate.now();
        }
        ventas = ventaRepository.findByFechaBetweenOrderByFechaDescHoraDescIdDesc(desde, hasta);
        return ventas.stream().filter(v -> !"2".equals(v.getEstado())).toList();
    }
    
    /**
     * Buscar venta por ID
     */
    public Venta buscarPorId(Long id) {
        return ventaRepository.findById(id).orElse(null);
    }
    
    /**
     * Obtener detalles de una venta
     */
    public List<VentaDetalle> obtenerDetallesPorVenta(Venta venta) {
        return ventaDetalleRepository.findByVenta(venta);
    }

    public List<VentaDetalle> obtenerDetallesParaReporte() {
        return ventaDetalleRepository.findAllForReport();
    }
    
    /**
     * Actualizar una venta existente
     */
    @Transactional
    public void actualizarVenta(Venta venta) {
        ventaRepository.save(venta);
        if(auditoria!=null) auditoria.registrar(auditoria.actual(),"Venta actualizada","venta/"+venta.getId(),null,"Estado="+venta.getEstado()+" total="+venta.getTotal());
    }
    
    /**
     * Registrar venta múltiple (legacy) - CORREGIDO
     */
    @Transactional
    public void registrarVentaMultiple(String tipoComprobante, String documento, String nombre, 
                                       Long[] productoIds, Integer[] cantidades, Usuario usuarioLogeado) {
        if (!"NOTA DE VENTA".equalsIgnoreCase(tipoComprobante)) {
            throw new IllegalArgumentException("Solo se permite emitir notas de venta.");
        }
        
        // Validaciones
        if (productoIds == null || productoIds.length == 0) {
            throw new RuntimeException("No hay productos para registrar");
        }
        
        if (cantidades == null || cantidades.length == 0) {
            throw new RuntimeException("No hay cantidades para registrar");
        }
        
        if (productoIds.length != cantidades.length) {
            throw new RuntimeException("La cantidad de productos y cantidades no coincide");
        }
        
        // Registrar cliente
        if (documento != null && !documento.trim().isEmpty()) {
            Cliente cliente = clienteRepository.findByDocumento(documento).orElse(null);
            if (cliente == null) {
                cliente = new Cliente();
                cliente.setDocumento(documento);
                cliente.setNombre(nombre != null && !nombre.isEmpty() ? nombre : "CLIENTE GENERAL");
                clienteRepository.save(cliente);
            }
        }
        
        LocalDate fechaActual = LocalDate.now();
        String horaActual = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        
        // Usar un for con índice diferente para evitar conflictos
        for (int indice = 0; indice < productoIds.length; indice++) {
            Long idProducto = productoIds[indice];
            Integer cantidadProducto = cantidades[indice];
            
            // Validar que los datos sean válidos
            if (idProducto == null) {
                throw new RuntimeException("ID de producto inválido en la posición " + indice);
            }
            
            if (cantidadProducto == null || cantidadProducto <= 0) {
                throw new RuntimeException("Cantidad inválida para el producto en la posición " + indice);
            }
            
            // Buscar producto
            Producto producto = productoRepository.findByIdForUpdate(idProducto)
                    .orElseThrow(() -> new RuntimeException("Producto no encontrado con ID: " + idProducto));
            
            // Validar stock
            if (producto.getEstado() == null || producto.getEstado() != 1) {
                throw new RuntimeException("Producto no disponible para la venta: " + producto.getNombre());
            }
            int stockDisponible = producto.getStock() != null ? producto.getStock() : 0;
            if(reservas!=null)stockDisponible=reservas.disponible(producto);
            if (stockDisponible < cantidadProducto) {
                throw new RuntimeException("Stock insuficiente para: " + producto.getNombre() + 
                    ". Stock disponible: " + stockDisponible + ", solicitado: " + cantidadProducto);
            }
            
            // Crear venta
            Venta venta = new Venta();
            venta.setTipoComprobante(tipoComprobante);
            venta.setDocumentoCliente(documento);
            venta.setNombreCliente(nombre != null && !nombre.isEmpty() ? nombre : "CLIENTE GENERAL");
            venta.setProducto(producto);
            venta.setCantidad(cantidadProducto);
            venta.setPrecioVenta(producto.getPrecio());
            venta.setSubtotal(producto.getPrecio() * cantidadProducto);
            venta.setTotal(com.example.acceso.util.PrecioCantidad.total(producto,cantidadProducto,promocionService.precioPromocional(producto)));
            venta.setDescuento(venta.getSubtotal()-venta.getTotal());
            venta.setFecha(fechaActual);
            venta.setHora(horaActual);
            venta.setUsuario(usuarioLogeado);
            venta.setFormaPago("CONTADO");
            venta.setEstado("COMPLETADA");
            venta.setDeuda(0.0);
            
            if(lotes!=null) lotes.salida(producto,null,cantidadProducto,venta,"VENTA");
            // Actualizar stock
            int stockFisicoAnterior=producto.getStock()==null?0:producto.getStock();
            producto.setStock(stockFisicoAnterior - cantidadProducto);
            productoRepository.save(producto);
            if(inventarioGeneral!=null)inventarioGeneral.sincronizarGeneral(producto);
            
            // Guardar venta
            venta = ventaRepository.save(venta);
            registrarSalidaVenta(venta, producto, cantidadProducto, stockFisicoAnterior, usuarioLogeado);
        }
    }

    private void registrarSalidaVenta(Venta venta, Producto producto, Integer cantidad,
                                      int stockAnterior, Usuario usuario) {
        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setProducto(producto);
        movimiento.setTipo("SALIDA");
        movimiento.setMotivo("VENTA");
        movimiento.setCantidad(cantidad);
        movimiento.setStockAnterior(stockAnterior);
        movimiento.setStockPosterior(stockAnterior - cantidad);
        movimiento.setUsuario(usuario);
        movimiento.setVenta(venta);
        movimiento.setObservacion("Venta " + (venta.getNumeroDocumento() != null
                ? venta.getNumeroDocumento()
                : "#" + venta.getId()));
        movimientoInventarioRepository.save(movimiento);
    }
    
}
