package com.example.acceso.controller;

import com.example.acceso.model.*;
import com.example.acceso.service.*;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Controller
public class DashboardController {

    private final UsuarioService usuarioService;
    private final PermisoService permisoService;
    private final VentaService ventaService;
    private final ProductoService productoService;
    private final CompraService compraService;
    private final CobranzaService cobranzaService;
    private final PedidoService pedidoService;

    public DashboardController(UsuarioService usuarioService, PermisoService permisoService,
                               VentaService ventaService, ProductoService productoService,
                               CompraService compraService, CobranzaService cobranzaService,
                               PedidoService pedidoService) {
        this.usuarioService = usuarioService;
        this.permisoService = permisoService;
        this.ventaService = ventaService;
        this.productoService = productoService;
        this.compraService = compraService;
        this.cobranzaService = cobranzaService;
        this.pedidoService = pedidoService;
    }

    @GetMapping("/")
    public String dashboard(HttpSession session, Model model) {
        if (session.getAttribute("usuarioLogeado") == null) return "redirect:/inicio";
        Usuario usuario = (Usuario) session.getAttribute("usuarioLogeado");
        if (usuario.getCliente() != null) return "redirect:/inicio";
        model.addAttribute("totalUsuarios", usuarioService.contarUsuarios());
        model.addAttribute("totalProductos", productoService.contarProductosVisibles());
        model.addAttribute("pedidosPendientes", pedidoService.contarPendientes());
        if (session.getAttribute("misPermisos") == null && usuario.getPerfil() != null) {
            session.setAttribute("misPermisos", permisoService.listarPorPerfil(usuario.getPerfil()));
        }
        model.addAttribute("permisosUsuario", usuario.getPerfil() != null
                ? permisoService.listarPorPerfil(usuario.getPerfil()) : List.of());
        
        model.addAttribute("puedeGestionarCobranza",
                PermissionUtil.puedeEditar(session, "Historial de Ventas"));
        return "index";
    }

    @GetMapping("/reportes")
    public String reportesNode(HttpSession session, HttpServletRequest request) {
        if (session.getAttribute("usuarioLogeado") == null) return "redirect:/login";
        String query = request.getQueryString();
        return "redirect:/reportes-spring" + (query != null && !query.isBlank() ? "?" + query : "");
    }

    @GetMapping("/reportes-spring")
    public String reportes(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                           @RequestParam(required = false) Long usuarioId,
                           @RequestParam(required = false) String canal,
                           @RequestParam(required = false) Long productoId,
                           HttpSession session,
                           Model model) {
        if (session.getAttribute("usuarioLogeado") == null) return "redirect:/login";

        Usuario usuarioActual = (Usuario) session.getAttribute("usuarioLogeado");
        boolean esAdmin = usuarioActual.getPerfil() != null
                && "administrador".equalsIgnoreCase(usuarioActual.getPerfil().getNombre());
        Long vendedorFiltro = esAdmin ? usuarioId : usuarioActual.getId();

        Set<Long> ventasWeb = pedidoService.listarTodos().stream()
                .map(Pedido::getVenta)
                .filter(Objects::nonNull)
                .map(Venta::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, List<VentaDetalle>> detallesPorVenta = ventaService.obtenerDetallesParaReporte().stream()
                .filter(d -> d.getVenta() != null && d.getVenta().getId() != null)
                .collect(Collectors.groupingBy(d -> d.getVenta().getId()));

        List<Venta> ventas = ventaService.listarVentas(desde, hasta).stream()
                .filter(v -> "COMPLETADA".equalsIgnoreCase(v.getEstado()))
                .filter(v -> vendedorFiltro == null || (v.getUsuario() != null && vendedorFiltro.equals(v.getUsuario().getId())))
                .filter(v -> coincideCanal(v, ventasWeb, canal))
                .filter(v -> contieneProducto(v, detallesPorVenta.getOrDefault(v.getId(), List.of()), productoId))
                .sorted(Comparator.comparing(Venta::getFecha, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Venta::getHora, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        List<Compra> compras = compraService.listar();

        double totalVentas = ventas.stream().mapToDouble(v -> valor(v.getTotal())).sum();
        double totalCompras = compras.stream().mapToDouble(c -> valor(c.getTotal())).sum();
        double totalPorCobrar = ventas.stream()
                .filter(v -> "CREDITO".equalsIgnoreCase(v.getFormaPago()))
                .mapToDouble(v -> valor(v.getDeuda()))
                .sum();
        double flujoCaja = Math.max(0, totalVentas - totalPorCobrar);
        long contado = ventas.stream().filter(v -> "CONTADO".equalsIgnoreCase(v.getFormaPago())).count();
        long credito = ventas.stream().filter(v -> "CREDITO".equalsIgnoreCase(v.getFormaPago())).count();
        double ticketPromedio = ventas.isEmpty() ? 0 : totalVentas / ventas.size();
        Map<Long, Double> ultimoCostoPorProducto = ultimoCostoPorProducto(compras);

        Map<LocalDate, Double> ventasPorDiaGrafico = new LinkedHashMap<>();
        for (int i = 6; i >= 0; i--) ventasPorDiaGrafico.put(LocalDate.now().minusDays(i), 0.0);
        Map<LocalDate, ResumenMonto> ventasPorDia = new TreeMap<>(Comparator.reverseOrder());
        Map<String, ResumenMonto> ventasPorVendedor = new TreeMap<>();
        Map<String, ResumenMonto> ventasPorCanal = new LinkedHashMap<>();
        ventasPorCanal.put("Tienda fisica", new ResumenMonto());
        ventasPorCanal.put("Web", new ResumenMonto());
        Map<String, Double> ventasPorProducto = new HashMap<>();
        Map<String, ResumenProducto> productosResumen = new TreeMap<>();
        List<Map<String, Object>> ventasDetalle = new ArrayList<>();
        List<Map<String, Object>> productosDetalle = new ArrayList<>();
        int unidadesVendidas = 0;
        double gananciaEstimada = 0;
        for (Venta venta : ventas) {
            double totalVenta = valor(venta.getTotal());
            String canalVenta = canalVenta(venta, ventasWeb);
            String canalEtiqueta = "WEB".equals(canalVenta) ? "Web" : "Tienda fisica";
            String vendedor = venta.getUsuario() != null ? venta.getUsuario().getNombre() : "SISTEMA";

            if (ventasPorDiaGrafico.containsKey(venta.getFecha())) {
                ventasPorDiaGrafico.merge(venta.getFecha(), totalVenta, Double::sum);
            }
            ventasPorDia.computeIfAbsent(venta.getFecha(), k -> new ResumenMonto()).agregar(totalVenta);
            ventasPorVendedor.computeIfAbsent(vendedor, k -> new ResumenMonto()).agregar(totalVenta);
            ventasPorCanal.computeIfAbsent(canalEtiqueta, k -> new ResumenMonto()).agregar(totalVenta);

            List<VentaDetalle> detalles = detallesPorVenta.getOrDefault(venta.getId(), List.of());
            List<String> productos = new ArrayList<>();
            for (VentaDetalle detalle : detalles) {
                if (productoId != null && (detalle.getProducto() == null || !productoId.equals(detalle.getProducto().getId()))) {
                    continue;
                }
                String nombre = detalle.getProducto() != null ? detalle.getProducto().getNombre() : "Producto";
                productos.add(nombre + " x " + detalle.getCantidad());
                double totalLinea = valor(detalle.getSubtotal());
                int cantidad = detalle.getCantidad() != null ? detalle.getCantidad() : 0;
                unidadesVendidas += cantidad;
                gananciaEstimada += gananciaLinea(detalle.getProducto(), cantidad, totalLinea, ultimoCostoPorProducto);
                ventasPorProducto.merge(nombre, totalLinea, Double::sum);
                productosResumen.computeIfAbsent(nombre, k -> new ResumenProducto()).agregar(cantidad, totalLinea);
                productosDetalle.add(filaProducto(venta, nombre, cantidad, valor(detalle.getPrecioUnitario()), totalLinea, canalEtiqueta, vendedor));
            }
            if (productos.isEmpty() && venta.getProducto() != null
                    && (productoId == null || productoId.equals(venta.getProducto().getId()))) {
                productos.add(venta.getProducto().getNombre() + " x " + venta.getCantidad());
                int cantidad = venta.getCantidad() != null ? venta.getCantidad() : 0;
                double totalLinea = valor(venta.getTotal());
                unidadesVendidas += cantidad;
                gananciaEstimada += gananciaLinea(venta.getProducto(), cantidad, totalLinea, ultimoCostoPorProducto);
                ventasPorProducto.merge(venta.getProducto().getNombre(), totalLinea, Double::sum);
                productosResumen.computeIfAbsent(venta.getProducto().getNombre(), k -> new ResumenProducto()).agregar(cantidad, totalLinea);
                productosDetalle.add(filaProducto(venta, venta.getProducto().getNombre(), cantidad, valor(venta.getPrecioVenta()), totalLinea, canalEtiqueta, vendedor));
            }
            Map<String, Object> fila = new LinkedHashMap<>();
            fila.put("venta", venta);
            fila.put("productos", String.join(", ", productos));
            fila.put("canal", canalEtiqueta);
            fila.put("vendedor", vendedor);
            ventasDetalle.add(fila);
        }
        List<Map.Entry<String, Double>> topProductos = ventasPorProducto.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed()).limit(5).toList();
        List<Map.Entry<String, ResumenProducto>> productosVendidos = productosResumen.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue().total, a.getValue().total))
                .toList();
        List<Map.Entry<String, ResumenMonto>> vendedoresResumen = ventasPorVendedor.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue().total, a.getValue().total))
                .toList();

        model.addAttribute("totalVentas", totalVentas);
        model.addAttribute("flujoCaja", flujoCaja);
        model.addAttribute("gananciaEstimada", gananciaEstimada);
        model.addAttribute("gananciaCobrada", totalVentas == 0 ? 0 : gananciaEstimada * (flujoCaja / totalVentas));
        model.addAttribute("totalPorCobrar", totalPorCobrar);
        model.addAttribute("unidadesVendidas", unidadesVendidas);
        model.addAttribute("cantidadVentas", ventas.size());
        model.addAttribute("totalCompras", totalCompras);
        model.addAttribute("cantidadCompras", compras.size());
        model.addAttribute("ticketPromedio", ticketPromedio);
        model.addAttribute("porcentajeContado", porcentaje(contado, ventas.size()));
        model.addAttribute("porcentajeCredito", porcentaje(credito, ventas.size()));
        model.addAttribute("productosStockBajo", productoService.listarPorStockMinimo().size());
        model.addAttribute("ventasDetalle", ventasDetalle);
        model.addAttribute("productosDetalle", productosDetalle);
        model.addAttribute("ventasPorDia", ventasPorDia.entrySet().stream().toList());
        model.addAttribute("ventasPorVendedor", vendedoresResumen);
        model.addAttribute("ventasPorCanal", ventasPorCanal.entrySet().stream().toList());
        model.addAttribute("productosVendidos", productosVendidos);
        model.addAttribute("diasGrafico", ventasPorDiaGrafico.keySet().stream().map(LocalDate::toString).toList());
        model.addAttribute("ventasGrafico", ventasPorDiaGrafico.values());
        model.addAttribute("formasGrafico", List.of(contado, credito));
        model.addAttribute("canalesGrafico", ventasPorCanal.values().stream().map(r -> r.total).toList());
        model.addAttribute("productosGrafico", topProductos.stream().map(Map.Entry::getKey).toList());
        model.addAttribute("productosValoresGrafico", topProductos.stream().map(Map.Entry::getValue).toList());
        model.addAttribute("productos", productoService.listarTodos());
        model.addAttribute("vendedores", usuarioService.listarUsuarios());
        model.addAttribute("esAdmin", esAdmin);
        model.addAttribute("desdeFiltro", desde);
        model.addAttribute("hastaFiltro", hasta);
        model.addAttribute("usuarioIdFiltro", usuarioId);
        model.addAttribute("canalFiltro", canal);
        model.addAttribute("productoIdFiltro", productoId);
        return "reportes";
    }

    private boolean coincideCanal(Venta venta, Set<Long> ventasWeb, String canal) {
        if (canal == null || canal.isBlank()) return true;
        return canal.equalsIgnoreCase(canalVenta(venta, ventasWeb));
    }

    private String canalVenta(Venta venta, Set<Long> ventasWeb) {
        return venta != null && venta.getId() != null && ventasWeb.contains(venta.getId()) ? "WEB" : "TIENDA";
    }

    private boolean contieneProducto(Venta venta, List<VentaDetalle> detalles, Long productoId) {
        if (productoId == null) return true;
        boolean enDetalle = detalles.stream()
                .anyMatch(d -> d.getProducto() != null && productoId.equals(d.getProducto().getId()));
        return enDetalle || (venta.getProducto() != null && productoId.equals(venta.getProducto().getId()));
    }

    private Map<String, Object> filaProducto(Venta venta, String producto, int cantidad, double precio,
                                             double total, String canal, String vendedor) {
        Map<String, Object> fila = new LinkedHashMap<>();
        fila.put("fecha", venta.getFecha());
        fila.put("hora", venta.getHora());
        fila.put("comprobante", venta.getNumeroDocumento());
        fila.put("cliente", venta.getNombreCliente());
        fila.put("producto", producto);
        fila.put("cantidad", cantidad);
        fila.put("precio", precio);
        fila.put("total", total);
        fila.put("canal", canal);
        fila.put("vendedor", vendedor);
        return fila;
    }

    private double valor(Double valor) {
        return valor != null ? valor : 0;
    }

    private Map<Long, Double> ultimoCostoPorProducto(List<Compra> compras) {
        Map<Long, Double> costos = new HashMap<>();
        compras.stream()
                .sorted(Comparator.comparing(Compra::getFecha, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(compra -> compra.getDetalles().forEach(detalle -> {
                    if (detalle.getProducto() != null && detalle.getProducto().getId() != null) {
                        costos.put(detalle.getProducto().getId(), valor(detalle.getCostoUnitario()));
                    }
                }));
        return costos;
    }

    private double gananciaLinea(Producto producto, int cantidad, double totalLinea, Map<Long, Double> costos) {
        if (producto == null || producto.getId() == null || cantidad <= 0) return 0;
        Double costoUnitario = costos.get(producto.getId());
        if (costoUnitario == null || costoUnitario <= 0) return 0;
        return Math.max(0, totalLinea - (costoUnitario * cantidad));
    }

    private double porcentaje(long cantidad, int total) {
        return total == 0 ? 0 : Math.round(cantidad * 10000.0 / total) / 100.0;
    }

    public static class ResumenMonto {
        private int cantidad;
        private double total;

        public void agregar(double monto) {
            cantidad++;
            total += monto;
        }

        public int getCantidad() { return cantidad; }
        public double getTotal() { return total; }
    }

    public static class ResumenProducto {
        private int cantidad;
        private double total;

        public void agregar(int unidades, double monto) {
            cantidad += unidades;
            total += monto;
        }

        public int getCantidad() { return cantidad; }
        public double getTotal() { return total; }
    }
}
