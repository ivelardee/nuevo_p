package com.example.acceso.service;

import com.example.acceso.model.HistorialIngreso;
import com.example.acceso.model.MovimientoInventario;
import com.example.acceso.model.Producto;
import com.example.acceso.model.Usuario;
import com.example.acceso.model.Venta;
import com.example.acceso.model.VentaDetalle;
import com.example.acceso.repository.HistorialIngresoRepository;
import com.example.acceso.repository.MovimientoInventarioRepository;
import com.example.acceso.repository.ProductoRepository;
import com.example.acceso.repository.VentaDetalleRepository;
import com.example.acceso.repository.VentaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class InventarioService {
 @Autowired private AuditoriaService auditoria;
 @org.springframework.beans.factory.annotation.Autowired(required=false) private ReservaService reservas;

 @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager entityManager;

 @org.springframework.beans.factory.annotation.Autowired(required=false) private LoteService lotes;


    @Autowired private ProductoRepository productoRepository;
    @Autowired private com.example.acceso.repository.UbicacionInventarioRepository ubicaciones;
    @Autowired private com.example.acceso.repository.InventarioUbicacionRepository existencias;
    @Transactional
    public void sincronizarGeneral(Producto p) {
        ubicaciones.findByCodigo(UbicacionInventarioService.CODIGO_ALMACEN_GENERAL).ifPresent(u -> {
            var i=existencias.bloquear(p.getId(),u.getId()).orElseGet(() -> {
                var nuevo=new com.example.acceso.model.InventarioUbicacion();nuevo.setProducto(p);nuevo.setUbicacion(u);return nuevo;
            });i.setStock(p.getStock());existencias.save(i);
        });
    }
    @Autowired private HistorialIngresoRepository historialRepository;
    @Autowired private MovimientoInventarioRepository movimientoRepository;
    @Autowired private VentaDetalleRepository ventaDetalleRepository;
    @Autowired private VentaRepository ventaRepository;

    private static final List<String> MOTIVOS_ENTRADA = List.of("COMPRA", "DEVOLUCION_CLIENTE", "AJUSTE_ENTRADA");
    private static final List<String> MOTIVOS_SALIDA = List.of("DANIO", "AJUSTE_SALIDA");

    @Transactional
    public void ingresarStock(Long productoId, Integer cantidad, Usuario usuario) {
        if (productoId == null) {
            throw new IllegalArgumentException("Selecciona un producto valido.");
        }
        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a cero.");
        }

        Producto producto = productoRepository.findByIdForUpdate(productoId)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado"));

        if(entityManager!=null)entityManager.refresh(producto,jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        int stockActual = producto.getStock() != null ? producto.getStock() : 0;
        producto.setStock(com.example.acceso.util.CantidadStock.sumar(stockActual,cantidad));
        productoRepository.save(producto);
        sincronizarGeneral(producto);

        HistorialIngreso historial = new HistorialIngreso();
        historial.setProducto(producto);
        historial.setCantidad(cantidad);
        historial.setUsuario(usuario);
        historialRepository.save(historial);

        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setProducto(producto);
        movimiento.setTipo("ENTRADA");
        movimiento.setMotivo("COMPRA");
        movimiento.setCantidad(cantidad);
        movimiento.setStockAnterior(stockActual);
        movimiento.setStockPosterior(com.example.acceso.util.CantidadStock.sumar(stockActual,cantidad));
        movimiento.setUsuario(usuario);
        movimiento.setObservacion("Ingreso registrado desde compra.");
        movimientoRepository.save(movimiento);
        auditar(movimiento);
    }

    @Transactional
    public void ingresarStock(Long productoId, Integer cantidad, Usuario usuario, String lote, LocalDate vencimiento) {
        com.example.acceso.util.IngresoValidator.validar(lote, vencimiento);
        Producto producto=productoRepository.findByIdForUpdate(productoId).orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
        if(entityManager!=null)entityManager.refresh(producto,jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        if(cantidad==null || cantidad<=0) throw new IllegalArgumentException("Cantidad inválida");
        int anterior=producto.getStock()==null?0:producto.getStock();
        producto.setStock(com.example.acceso.util.CantidadStock.sumar(anterior,cantidad)); productoRepository.save(producto);
        sincronizarGeneral(producto);
        if(lotes!=null)lotes.entrada(producto,null,cantidad,lote,vencimiento);
        HistorialIngreso h=new HistorialIngreso();h.setProducto(producto);h.setCantidad(cantidad);h.setUsuario(usuario);
        h.setLote(lote.trim());h.setFechaVencimiento(vencimiento);historialRepository.save(h);
        MovimientoInventario m=new MovimientoInventario();m.setProducto(producto);m.setCantidad(cantidad);m.setUsuario(usuario);
        m.setTipo("ENTRADA");m.setMotivo("COMPRA");m.setStockAnterior(anterior);m.setStockPosterior(producto.getStock());
        m.setLote(lote.trim());m.setFechaVencimiento(vencimiento);m.setObservacion("Ingreso por compra");movimientoRepository.save(m);auditar(m);
    }
    @Transactional
    public MovimientoInventario registrarMovimiento(Long productoId,String tipo,String motivo,Integer cantidad,String observacion,Usuario usuario,String lote,LocalDate vencimiento) {
        if("ENTRADA".equalsIgnoreCase(tipo)) com.example.acceso.util.IngresoValidator.validar(lote,vencimiento);
        MovimientoInventario m=registrarMovimiento(productoId,tipo,motivo,cantidad,observacion,usuario);
        if("ENTRADA".equals(m.getTipo())) {m.setLote(lote.trim());m.setFechaVencimiento(vencimiento);if(lotes!=null)lotes.entrada(m.getProducto(),null,cantidad,lote,vencimiento);}
        return movimientoRepository.save(m);
    }
    public List<HistorialIngreso> obtenerHistorialIngresos() {
        return historialRepository.findAllByOrderByFechaIngresoDesc();
    }

    @Transactional
    public MovimientoInventario registrarMovimiento(Long productoId, String tipo, String motivo,
                                                    Integer cantidad, String observacion,
                                                    Usuario usuario) {
        if (productoId == null) throw new IllegalArgumentException("Selecciona un producto valido.");
        if (cantidad == null || cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor a cero.");

        String tipoNormalizado = tipo != null ? tipo.trim().toUpperCase() : "";
        String motivoNormalizado = motivo != null ? motivo.trim().toUpperCase() : "";
        if (!"ENTRADA".equals(tipoNormalizado) && !"SALIDA".equals(tipoNormalizado)) {
            throw new IllegalArgumentException("El tipo de movimiento no es valido.");
        }
        List<String> motivosPermitidos = "ENTRADA".equals(tipoNormalizado) ? MOTIVOS_ENTRADA : MOTIVOS_SALIDA;
        if (!motivosPermitidos.contains(motivoNormalizado)) {
            throw new IllegalArgumentException("El motivo no corresponde al tipo de movimiento.");
        }

        Producto producto = productoRepository.findByIdForUpdate(productoId)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado."));
        if(entityManager!=null)entityManager.refresh(producto,jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        int stockAnterior = producto.getStock() != null ? producto.getStock() : 0;
        if("SALIDA".equals(tipoNormalizado) && reservas!=null && cantidad>Math.max(0,stockAnterior-reservas.comprometido(producto)))throw new IllegalArgumentException("La salida afecta stock reservado para pedidos");
        if ("SALIDA".equals(tipoNormalizado) && cantidad > stockAnterior) {
            throw new IllegalArgumentException("La salida supera el stock disponible.");
        }

        if("SALIDA".equals(tipoNormalizado) && lotes!=null)lotes.salida(producto,null,cantidad,null,motivoNormalizado);
        int stockPosterior = "ENTRADA".equals(tipoNormalizado) ? com.example.acceso.util.CantidadStock.sumar(stockAnterior,cantidad) : stockAnterior - cantidad;
        producto.setStock(stockPosterior);
        productoRepository.save(producto);
        sincronizarGeneral(producto);

        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setProducto(producto);
        movimiento.setTipo(tipoNormalizado);
        movimiento.setMotivo(motivoNormalizado);
        movimiento.setCantidad(cantidad);
        movimiento.setStockAnterior(stockAnterior);
        movimiento.setStockPosterior(stockPosterior);
        movimiento.setUsuario(usuario);
        movimiento.setObservacion(observacion != null ? observacion.trim() : null);
        MovimientoInventario guardado=movimientoRepository.save(movimiento);
        auditar(movimiento);
        return guardado;
    }

    private void auditar(MovimientoInventario m) {
        if(auditoria!=null)auditoria.registrar(m.getUsuario(),"Movimiento de inventario registrado","producto/"+m.getProducto().getId(),AuditoriaService.datos("nombre",m.getProducto().getNombre(),"stock",m.getStockAnterior()),AuditoriaService.datos("nombre",m.getProducto().getNombre(),"stock",m.getStockPosterior(),"cantidad",m.getCantidad(),"tipo",m.getTipo(),"motivo",m.getMotivo(),"observacion",m.getObservacion()));
    }

    public List<MovimientoInventario> obtenerMovimientos(Long productoId) {
        List<MovimientoInventario> movimientos = new ArrayList<>(
                movimientoRepository.findByProductoIdOrderByFechaMovimientoDesc(productoId));

        for (VentaDetalle detalle : ventaDetalleRepository.findByProductoIdOrderByVentaFechaDescVentaHoraDesc(productoId)) {
            Venta venta = detalle.getVenta();
            if (esVentaCompletada(venta)
                    && !movimientoRepository.existsByVentaIdAndProductoIdAndMotivo(venta.getId(), productoId, "VENTA")) {
                movimientos.add(movimientoHistoricoVenta(
                        venta, detalle.getProducto(), detalle.getCantidad()));
            }
        }
        for (Venta venta : ventaRepository.findByProductoIdOrderByFechaDescHoraDesc(productoId)) {
            if (esVentaCompletada(venta) && venta.getCantidad() != null && venta.getCantidad() > 0
                    && !movimientoRepository.existsByVentaIdAndProductoIdAndMotivo(venta.getId(), productoId, "VENTA")) {
                movimientos.add(movimientoHistoricoVenta(venta, venta.getProducto(), venta.getCantidad()));
            }
        }

        movimientos.sort(Comparator.comparing(MovimientoInventario::getFechaMovimiento,
                Comparator.nullsLast(Comparator.reverseOrder())));
        reconstruirStockDeVentasHistoricas(movimientos);
        return movimientos;
    }

    private void reconstruirStockDeVentasHistoricas(List<MovimientoInventario> movimientos) {
        if (movimientos.isEmpty()) return;
        Producto producto = movimientos.get(0).getProducto();
        int stockReconstruido = producto != null && producto.getStock() != null ? producto.getStock() : 0;

        for (MovimientoInventario movimiento : movimientos) {
            if (movimiento.getId() == null && "VENTA".equals(movimiento.getMotivo())) {
                movimiento.setStockPosterior(stockReconstruido);
                movimiento.setStockAnterior(stockReconstruido + movimiento.getCantidad());
            }
            stockReconstruido = movimiento.getStockAnterior();
        }
    }

    private boolean esVentaCompletada(Venta venta) {
        return venta != null && !Boolean.TRUE.equals(venta.getStockSucursal()) && venta.getId() != null && "COMPLETADA".equalsIgnoreCase(venta.getEstado());
    }

    private MovimientoInventario movimientoHistoricoVenta(Venta venta, Producto producto, Integer cantidad) {
        int stockActual = producto != null && producto.getStock() != null ? producto.getStock() : 0;
        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setProducto(producto);
        movimiento.setTipo("SALIDA");
        movimiento.setMotivo("VENTA");
        movimiento.setCantidad(cantidad);
        movimiento.setStockAnterior(com.example.acceso.util.CantidadStock.sumar(stockActual,cantidad));
        movimiento.setStockPosterior(stockActual);
        movimiento.setUsuario(venta.getUsuario());
        movimiento.setVenta(venta);
        movimiento.setFechaMovimiento(fechaHoraVenta(venta));
        movimiento.setObservacion("Venta historica " + (venta.getNumeroDocumento() != null
                ? venta.getNumeroDocumento()
                : "#" + venta.getId()));
        return movimiento;
    }

    private LocalDateTime fechaHoraVenta(Venta venta) {
        LocalDate fecha = venta.getFecha() != null ? venta.getFecha() : LocalDate.now();
        try {
            return LocalDateTime.of(fecha, venta.getHora() != null ? LocalTime.parse(venta.getHora()) : LocalTime.MIDNIGHT);
        } catch (DateTimeParseException e) {
            return LocalDateTime.of(fecha, LocalTime.MIDNIGHT);
        }
    }
}
