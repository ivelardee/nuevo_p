package com.example.acceso.service;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class NotaCreditoService {
 @org.springframework.beans.factory.annotation.Autowired(required=false) private LoteService lotes;

    private static final Map<String, String> MOTIVOS = Map.of(
            "01", "Anulación de la operación", "02", "Anulación por error en el RUC",
            "03", "Corrección por error en la descripción", "04", "Descuento global",
            "05", "Descuento por ítem", "06", "Devolución total",
            "07", "Devolución por ítem", "08", "Bonificación",
            "09", "Disminución en el valor", "10", "Otros conceptos");

    private final NotaCreditoRepository notas;
    private final VentaRepository ventas;
    private final VentaDetalleRepository detallesVenta;
    private final ProductoRepository productos;
    private final MovimientoInventarioRepository movimientos;
    private final VentaCreditoRepository creditos;

    public NotaCreditoService(NotaCreditoRepository notas, VentaRepository ventas,
            VentaDetalleRepository detallesVenta, ProductoRepository productos,
            MovimientoInventarioRepository movimientos, VentaCreditoRepository creditos) {
        this.notas = notas; this.ventas = ventas; this.detallesVenta = detallesVenta;
        this.productos = productos; this.movimientos = movimientos; this.creditos = creditos;
    }

    public List<NotaCredito> listar() { return notas.findAllByOrderByFechaDesc(); }
    public Optional<NotaCredito> buscarPorVenta(Long ventaId) { return notas.findByVentaId(ventaId); }
    public Map<String, String> motivosSunat() { return MOTIVOS; }

    @Transactional
    public synchronized NotaCredito emitir(Long ventaId, String codigoMotivo, String sustento,
                                            List<ItemReversion> items, Usuario usuario) {
        if (usuario == null) throw new IllegalArgumentException("La sesión ha expirado.");
        Venta venta = ventas.findById(ventaId).orElseThrow(() -> new IllegalArgumentException("Venta no encontrada."));
        if (notas.findByVentaId(ventaId).isPresent() || "REVERSADA".equalsIgnoreCase(venta.getEstado()))
            throw new IllegalArgumentException("Esta venta ya tiene una nota de crédito.");
        String motivoOficial = MOTIVOS.get(codigoMotivo);
        if (motivoOficial == null) throw new IllegalArgumentException("Seleccione un motivo SUNAT válido.");
        if (sustento == null || sustento.trim().length() < 5)
            throw new IllegalArgumentException("Ingrese un sustento de al menos 5 caracteres.");
        if (items == null || items.isEmpty()) throw new IllegalArgumentException("Seleccione al menos un producto.");

        VentaCredito credito = creditos.findByVenta(venta).orElse(null);
        if (credito != null && credito.getPagoInicial() != null && credito.getPagoInicial() > 0)
            throw new IllegalArgumentException("La venta a crédito tiene pagos registrados. Regularice la devolución en caja antes de revertirla.");

        Map<Long, VentaDetalle> originales = new LinkedHashMap<>();
        for (VentaDetalle detalle : detallesVenta.findByVenta(venta)) originales.put(detalle.getId(), detalle);
        Set<Long> seleccionados = new HashSet<>();
        for (ItemReversion item : items) {
            if (item == null || !seleccionados.add(item.detalleId()))
                throw new IllegalArgumentException("Cada detalle debe aparecer una sola vez.");
            VentaDetalle original = originales.get(item.detalleId());
            if (original == null) throw new IllegalArgumentException("El detalle no pertenece a la venta.");
            if (item.cantidad() == null || item.cantidad() <= 0 || item.cantidad() > original.getCantidad())
                throw new IllegalArgumentException("Cantidad de devolucion invalida.");
            normalizarDestino(item.destino());
        }
        Map<Long, BigDecimal> importesNetos = distribuirTotal(venta, originales);
        NotaCredito nota = new NotaCredito();
        long correlativo = notas.findTopByOrderByIdDesc().map(n -> n.getId() + 1).orElse(1L);
        nota.setNumero(String.format("BC01-%08d", correlativo));
        nota.setVenta(venta); nota.setCodigoMotivo(codigoMotivo);
        nota.setMotivo(motivoOficial + ": " + sustento.trim());
        nota.setUsuario(usuario); nota.setFecha(LocalDateTime.now());
        BigDecimal total = BigDecimal.ZERO;
        int cantidadRevertida = 0;
        int cantidadOriginal = originales.values().stream().mapToInt(d -> d.getCantidad() == null ? 0 : d.getCantidad()).sum();

        for (ItemReversion item : items) {
            VentaDetalle original = originales.get(item.detalleId());
            String destino = normalizarDestino(item.destino());
            Producto producto = productos.findByIdForUpdate(original.getProducto().getId()).orElseThrow();
            NotaCreditoDetalle detalle = new NotaCreditoDetalle();
            detalle.setNotaCredito(nota); detalle.setProducto(producto); detalle.setCantidad(item.cantidad());
            BigDecimal importe = importesNetos.get(original.getId())
                    .multiply(BigDecimal.valueOf(item.cantidad()))
                    .divide(BigDecimal.valueOf(original.getCantidad()), 2, RoundingMode.HALF_UP);
            detalle.setPrecioUnitario(importe.divide(BigDecimal.valueOf(item.cantidad()), 12, RoundingMode.HALF_UP).doubleValue());
            detalle.setDestino(destino);
            nota.getDetalles().add(detalle);
            total = total.add(importe);
            cantidadRevertida += item.cantidad();
            if ("STOCK".equals(destino)) reponerStock(venta, producto, item.cantidad(), usuario, nota.getNumero());
        }
        boolean totalCompleto = cantidadRevertida == cantidadOriginal;
        nota.setAlcance(totalCompleto ? "TOTAL" : "PARCIAL");
        nota.setTotal(total.doubleValue());
        venta.setEstado(totalCompleto ? "REVERSADA" : "AJUSTADA");
        venta.setNota((venta.getNota() == null ? "" : venta.getNota() + "\n") + "Afectada por " + nota.getNumero());
        ventas.save(venta);
        return notas.save(nota);
    }

    // Distribuir centimos por acumulados evita que una devolucion total exceda lo pagado.
    private Map<Long, BigDecimal> distribuirTotal(Venta venta, Map<Long, VentaDetalle> originales) {
        BigDecimal bruto = originales.values().stream()
                .map(d -> BigDecimal.valueOf(d.getPrecioUnitario()).multiply(BigDecimal.valueOf(d.getCantidad())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (bruto.signum() <= 0 || venta.getTotal() == null || !Double.isFinite(venta.getTotal()) || venta.getTotal() < 0)
            throw new IllegalArgumentException("Importes de venta invalidos.");
        BigDecimal neto = BigDecimal.valueOf(venta.getTotal()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal acumulado = BigDecimal.ZERO;
        BigDecimal asignado = BigDecimal.ZERO;
        Map<Long, BigDecimal> resultado = new HashMap<>();
        for (VentaDetalle detalle : originales.values().stream().sorted(Comparator.comparing(VentaDetalle::getId)).toList()) {
            acumulado = acumulado.add(BigDecimal.valueOf(detalle.getPrecioUnitario()).multiply(BigDecimal.valueOf(detalle.getCantidad())));
            BigDecimal hastaAqui = neto.multiply(acumulado).divide(bruto, 2, RoundingMode.HALF_UP);
            resultado.put(detalle.getId(), hastaAqui.subtract(asignado));
            asignado = hastaAqui;
        }
        return resultado;
    }

    private String normalizarDestino(String destino) {
        String valor = destino == null ? "SIN_RETORNO" : destino.trim().toUpperCase();
        if (!Set.of("STOCK", "MERMA", "SIN_RETORNO").contains(valor))
            throw new IllegalArgumentException("Destino de devolución inválido.");
        return valor;
    }

    @org.springframework.beans.factory.annotation.Autowired private InventarioService inventarioService;
    @org.springframework.beans.factory.annotation.Autowired private InventarioUbicacionRepository inventarioSucursal;
    @org.springframework.beans.factory.annotation.Autowired private MovimientoUbicacionRepository movimientosSucursal;
    private void reponerStock(Venta venta, Producto producto, int cantidad, Usuario usuario, String referencia) {
        if(lotes!=null) lotes.devolver(venta,producto,cantidad);
        if(venta.getCajaSesion()!=null && Boolean.TRUE.equals(venta.getStockSucursal())) {
            var tienda=venta.getCajaSesion().getTienda();
            var inv=inventarioSucursal.bloquear(producto.getId(),tienda.getId()).orElseThrow(() -> new IllegalArgumentException("Inventario de sucursal no encontrado"));
            int anterior=inv.getStock();inv.setStock(com.example.acceso.util.CantidadStock.sumar(anterior,cantidad));inventarioSucursal.save(inv);
            MovimientoUbicacion m=new MovimientoUbicacion();m.setUbicacion(tienda);m.setProducto(producto);
            m.setTipo("ENTRADA");m.setMotivo("DEVOLUCION_CLIENTE");m.setCantidad(cantidad);m.setStockAnterior(anterior);m.setStockPosterior(inv.getStock());m.setUsuario(usuario);m.setReferencia(referencia);movimientosSucursal.save(m);return;
        }
        int anterior = producto.getStock() == null ? 0 : producto.getStock();
        producto.setStock(com.example.acceso.util.CantidadStock.sumar(anterior,cantidad));
        productos.save(producto);
        inventarioService.sincronizarGeneral(producto);
        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setProducto(producto); movimiento.setTipo("ENTRADA");
        movimiento.setMotivo("DEVOLUCION_VENTA"); movimiento.setCantidad(cantidad);
        movimiento.setStockAnterior(anterior); movimiento.setStockPosterior(com.example.acceso.util.CantidadStock.sumar(anterior,cantidad));
        movimiento.setUsuario(usuario); movimiento.setVenta(venta);
        movimiento.setObservacion("Reposición por nota de crédito " + referencia);
        movimiento.setFechaMovimiento(LocalDateTime.now()); movimientos.save(movimiento);
    }

    public record ItemReversion(Long detalleId, Integer cantidad, String destino) {}
}
