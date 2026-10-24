package com.example.acceso.controller;

import com.example.acceso.model.*;
import com.example.acceso.service.*;
import com.example.acceso.util.PermissionUtil;
import com.example.acceso.util.MetodoPagoUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.*;

@Controller
@RequestMapping("/ventas")
public class VentaController {
    
    @Autowired private CajaService cajaService;
    @Autowired private ProductoService productoService;
    @Autowired private ClienteService clienteService;
    @Autowired private ApiService apiService;
    @Autowired private VentaService ventaService;
    @Autowired private VentaCreditoService ventaCreditoService;
    @Autowired private SerieComprobanteService serieComprobanteService;
    @Autowired private PdfService pdfService;
    @Autowired private CorreoService correoService;
    @Autowired private CotizacionService cotizacionService;
    @Autowired private PromocionService promocionService;
    @Autowired private com.example.acceso.service.CuponConvenioService cuponConvenioService;
    @Autowired private UsuarioService usuarioService;

    private static final String OPCION_NUEVA_VENTA = "Nueva Venta";
    private static final String OPCION_HISTORIAL_VENTAS = "Historial de Ventas";

    private List<Venta> ventasPermitidas(List<Venta> ventas, HttpSession session) {
        Usuario u=(Usuario)session.getAttribute("usuarioLogeado");
        if (!Boolean.TRUE.equals(u.getCuentaSucursal())) return ventas;
        return ventas.stream().filter(v -> v.getCajaSesion()!=null && u.getUbicacionInventario()!=null &&
            v.getCajaSesion().getTienda().getId().equals(u.getUbicacionInventario().getId())).toList();
    }

    // ========== VISTAS PRINCIPALES ==========
    
    @GetMapping("/nueva")
    public String nuevaVenta(@RequestParam(required = false) Long cotizacionId, HttpSession session, Model model) {
        if (session.getAttribute("usuarioLogeado") == null) {
            return "redirect:/login";
        }
        if (!PermissionUtil.puedeVer(session, OPCION_NUEVA_VENTA)) {
            return "redirect:/?error=sinPermiso";
        }
        model.addAttribute("ventas", ventasPermitidas(ventaService.listarVentas(null, null), session));
        model.addAttribute("desde", null);
        model.addAttribute("hasta", null);
        model.addAttribute("cotizacionIdInicial", cotizacionId);
        model.addAttribute("modoNuevaVenta", true);
        return "venta-listar";
    }

    @GetMapping("/pago")
    public String pagoVenta(HttpSession session, Model model) {
        String vista = nuevaVenta(null, session, model);
        if (vista.startsWith("redirect:")) return vista;
        model.addAttribute("modoPago", true);
        return "venta-pago";
    }
    
    @GetMapping("/listar")
    public String listarVentas(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                               HttpSession session, Model model) {
        if (session.getAttribute("usuarioLogeado") == null) {
            return "redirect:/login";
        }
        if (!PermissionUtil.puedeVer(session, OPCION_HISTORIAL_VENTAS)) {
            return "redirect:/?error=sinPermiso";
        }
        
        model.addAttribute("ventas", ventasPermitidas(ventaService.listarVentas(desde, hasta), session));
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("modoNuevaVenta", false);
        return "venta-listar";
    }

    @GetMapping("/historial")
    public String historialVentas(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                                  @RequestParam(required = false) Long usuarioId,
                                  @RequestParam(required = false) String tipoComprobante,
                                  @RequestParam(required = false) Long productoId,
                                  HttpSession session, Model model) {
        if (session.getAttribute("usuarioLogeado") == null) return "redirect:/login";
        StringBuilder redirect = new StringBuilder("redirect:/ventas/listar");
        List<String> parametros = new ArrayList<>();
        if (fecha != null) parametros.add("desde=" + fecha + "&hasta=" + fecha);
        if (usuarioId != null) parametros.add("usuarioId=" + usuarioId);
        if (productoId != null) parametros.add("productoId=" + productoId);
        if (!parametros.isEmpty()) redirect.append("?").append(String.join("&", parametros));
        return redirect.toString();
    }

    private boolean coincideFiltro(Venta venta, Producto producto, LocalDate fecha, Long usuarioId,
                                   String tipoComprobante, Long productoId) {
        if (venta == null || !"COMPLETADA".equalsIgnoreCase(venta.getEstado())) return false;
        if (fecha != null && !fecha.equals(venta.getFecha())) return false;
        if (usuarioId != null && (venta.getUsuario() == null || !usuarioId.equals(venta.getUsuario().getId()))) return false;
        if (productoId != null && (producto == null || !productoId.equals(producto.getId()))) return false;
        String comprobante = tipoComprobanteVenta(venta);
        return tipoComprobante == null || tipoComprobante.isBlank()
                || tipoComprobante.equalsIgnoreCase(comprobante);
    }

    private Object[] filaHistorial(Venta venta, Producto producto, Integer cantidad, Double precio, Double total) {
        return new Object[]{
                venta.getFecha(),
                venta.getHora(),
                venta.getUsuario() != null ? venta.getUsuario().getNombre() : "SISTEMA",
                tipoComprobanteVenta(venta),
                venta.getDocumentoCliente(),
                venta.getNombreCliente(),
                producto != null ? producto.getNombre() : "Producto no disponible",
                cantidad != null ? cantidad : 0,
                precio != null ? precio : 0.0,
                total != null ? total : 0.0
        };
    }

    private String tipoComprobanteVenta(Venta venta) {
        if (venta.getTipoComprobante() != null && !venta.getTipoComprobante().isBlank()) {
            return venta.getTipoComprobante().toUpperCase();
        }
        if (venta.getSerieComprobante() != null && venta.getSerieComprobante().getNombre() != null) {
            return venta.getSerieComprobante().getNombre().toUpperCase();
        }
        return "VENTA";
    }

    // ========== API PARA SERIES DE COMPROBANTE ==========
    
    @GetMapping("/api/series-comprobante")
    @ResponseBody
    public ResponseEntity<?> obtenerSeriesComprobante() {
        try {
            List<SerieComprobante> series = serieComprobanteService.listarNotasVenta();
            List<Map<String, Object>> resultado = new ArrayList<>();
            for (SerieComprobante s : series) {
                Map<String, Object> map = new HashMap<>();
                map.put("id", s.getId());
                map.put("nombre", s.getNombre());
                map.put("codigo", s.getCodigo());
                map.put("correlativoActual", s.getCorrelativoActual());
                map.put("activo", s.getActivo());
                resultado.add(map);
            }
            return ResponseEntity.ok(resultado);
        } catch (Exception e) {
            System.err.println("Error en /api/series-comprobante: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).body("Error al cargar series: " + e.getMessage());
        }
    }
    
    // ========== API PARA CLIENTES ==========
    
    @GetMapping("/buscar-cliente/{documento}")
    @ResponseBody
    public Map<String, Object> buscarCliente(@PathVariable String documento) {
        return apiService.consultarDocumento(documento);
    }
    
    @GetMapping("/cliente/{documento}")
    @ResponseBody
    public Map<String, Object> buscarClienteBD(@PathVariable String documento) {
        Map<String, Object> respuesta = new HashMap<>();
        try {
            Cliente cliente = clienteService.buscarPorDocumento(documento);
            if (cliente != null) {
                Map<String, Object> datosApi = apiService.consultarDocumento(documento);
                String nombreCompleto = obtenerNombreCompleto(datosApi);
                if (nombreCompleto != null && !nombreCompleto.equalsIgnoreCase(cliente.getNombre())) {
                    cliente.setNombre(nombreCompleto);
                    clienteService.guardar(cliente);
                }
                respuesta.put("existe", true);
                respuesta.put("nombre", cliente.getNombre());
                respuesta.put("documento", cliente.getDocumento());
            } else {
                respuesta.put("existe", false);
            }
        } catch (Exception e) {
            respuesta.put("existe", false);
            respuesta.put("error", e.getMessage());
        }
        return respuesta;
    }

    private String obtenerNombreCompleto(Map<String, Object> datos) {
        if (datos == null || Boolean.TRUE.equals(datos.get("error"))) return null;
        for (String clave : List.of("nombre_completo", "nombreCompleto", "razon_social", "nombre_o_razon_social")) {
            Object valor = datos.get(clave);
            if (valor != null && !valor.toString().isBlank()) return valor.toString().trim();
        }
        return null;
    }
    
    // ========== API PARA VALIDAR STOCK ==========
    
    @GetMapping("/validar-stock/{productoId}/{cantidad}")
    @ResponseBody
    public Map<String, Object> validarStock(@PathVariable Long productoId, @PathVariable Integer cantidad) {
        Map<String, Object> respuesta = new HashMap<>();
        try {
            Producto producto = productoService.buscarPorId(productoId);
            if (producto == null) {
                respuesta.put("valido", false);
                respuesta.put("mensaje", "Producto no encontrado");
            } else if (producto.getEstado() == null || producto.getEstado() != 1) {
                respuesta.put("valido", false);
                respuesta.put("mensaje", "Producto no disponible para la venta");
                respuesta.put("stockDisponible", producto.getStock() != null ? producto.getStock() : 0);
            } else if (cantidad == null || cantidad <= 0) {
                respuesta.put("valido", false);
                respuesta.put("mensaje", "La cantidad debe ser mayor a cero");
                respuesta.put("stockDisponible", producto.getStock() != null ? producto.getStock() : 0);
            } else if ((producto.getStock() != null ? producto.getStock() : 0) < cantidad) {
                respuesta.put("valido", false);
                respuesta.put("mensaje", "Stock insuficiente. Disponible: " + (producto.getStock() != null ? producto.getStock() : 0));
                respuesta.put("stockDisponible", producto.getStock() != null ? producto.getStock() : 0);
            } else {
                respuesta.put("valido", true);
                respuesta.put("stockDisponible", producto.getStock() != null ? producto.getStock() : 0);
            }
        } catch (Exception e) {
            respuesta.put("valido", false);
            respuesta.put("mensaje", "Error al validar stock: " + e.getMessage());
        }
        return respuesta;
    }
    
    // ========== GUARDAR VENTA ==========
    
    @PostMapping("/guardar")
    @ResponseBody
    @Transactional
    public Map<String, Object> guardarVenta(@RequestBody Map<String, Object> data, HttpSession session) {
        Map<String, Object> respuesta = new HashMap<>();
        try {
            Usuario usuario = (Usuario) session.getAttribute("usuarioLogeado");
            if (usuario == null) {
                respuesta.put("status", "error");
                respuesta.put("message", "Usuario no autenticado");
                return respuesta;
            }
            if (!PermissionUtil.puedeCrear(session, OPCION_NUEVA_VENTA)) {
                respuesta.put("status", "error");
                respuesta.put("message", "No tienes permiso para registrar ventas");
                return respuesta;
            }
            
            CajaSesion caja = cajaService.validar(usuario, data.get("cajaSesionId") == null ? null : Long.valueOf(data.get("cajaSesionId").toString()));
            Usuario vendedor = cajaService.vendedor(caja, data.get("vendedorId") == null ? null : Long.valueOf(data.get("vendedorId").toString()));
            Long serieId = Long.valueOf(data.get("serieComprobanteId").toString());
            String documentoCliente = data.get("documentoCliente") != null ? data.get("documentoCliente").toString().trim() : "";
            String nombreCliente = data.get("nombreCliente") != null ? data.get("nombreCliente").toString().trim() : "";
            boolean sinCliente = Boolean.parseBoolean(String.valueOf(data.getOrDefault("sinCliente", false)));
            if (sinCliente) {
                documentoCliente = "";
                nombreCliente = "CLIENTE GENERAL";
            } else if (documentoCliente.isBlank() || nombreCliente.isBlank()) {
                throw new IllegalArgumentException("Busca un cliente o selecciona Sin cliente");
            }
            String formaPago = data.get("formaPago").toString();
            if (!"CONTADO".equals(formaPago)) {
                throw new IllegalArgumentException("Solo se permiten ventas al contado");
            }
            if (sinCliente && "CREDITO".equals(formaPago)) {
                throw new IllegalArgumentException("Las ventas a credito requieren un cliente identificado");
            }
            Double pagoInicial = data.get("pagoInicial") != null ? Double.valueOf(data.get("pagoInicial").toString()) : 0.0;
            String metodoPago = data.get("metodoPago") != null ? data.get("metodoPago").toString() : null;
            Double montoRecibido = data.get("montoRecibido") != null ? Double.valueOf(data.get("montoRecibido").toString()) : null;
            Double totalSolicitado = data.get("total") != null ? Double.valueOf(data.get("total").toString()) : 0.0;
            Integer numeroCuotas = null;
            String intervaloPago = null;
            if ("CONTADO".equals(formaPago) || pagoInicial > 0) {
                metodoPago = MetodoPagoUtil.validar(metodoPago);
            }
            double montoCobrar = "CREDITO".equals(formaPago) ? pagoInicial : totalSolicitado;
            if ("EFECTIVO".equals(metodoPago) && montoCobrar > 0
                    && (montoRecibido == null || !Double.isFinite(montoRecibido) || montoRecibido < montoCobrar)) {
                throw new IllegalArgumentException("El monto recibido en efectivo es insuficiente");
            }
            if ("CREDITO".equals(formaPago)) {
                numeroCuotas = Integer.valueOf(data.get("numeroCuotas").toString());
                intervaloPago = data.get("intervaloPago").toString();
                if (numeroCuotas < 1 || numeroCuotas > 24) {
                    throw new IllegalArgumentException("Numero de cuotas invalido");
                }
                if (!Set.of("SEMANAL", "QUINCENAL", "MENSUAL").contains(intervaloPago)) {
                    throw new IllegalArgumentException("Intervalo de pago invalido");
                }
                if (pagoInicial < 0) {
                    throw new IllegalArgumentException("Pago inicial invalido");
                }
            }
            String tipoDescuento = data.get("tipoDescuento") != null ? data.get("tipoDescuento").toString() : "NINGUNO";
            Double valorDescuento = data.get("valorDescuento") != null ? Double.valueOf(data.get("valorDescuento").toString()) : 0.0;
            if (!"NINGUNO".equalsIgnoreCase(tipoDescuento) && valorDescuento > 0
                    && !promocionService.validarClave(data.get("claveDescuento") != null ? data.get("claveDescuento").toString() : null)) {
                throw new IllegalArgumentException("La clave para aplicar el descuento manual es invalida");
            }
            
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> productosData = (List<Map<String, Object>>) data.get("productos");
            if (productosData == null || productosData.isEmpty()) {
                throw new IllegalArgumentException("Agrega al menos un producto");
            }
            List<DetalleVentaDTO> detalles = new ArrayList<>();
            for (Map<String, Object> prod : productosData) {
                DetalleVentaDTO detalle = new DetalleVentaDTO();
                detalle.setProductoId(Long.valueOf(prod.get("id").toString()));
                detalle.setCantidad(Integer.valueOf(prod.get("cantidad").toString()));
                detalle.setPrecioUnitario(Double.valueOf(prod.get("precio").toString()));
                detalles.add(detalle);
            }
            String codigoCupon = data.get("codigoCupon") == null ? null : data.get("codigoCupon").toString();
            com.example.acceso.model.CuponConvenio cuponUsado = null;
            if (codigoCupon != null && !codigoCupon.isBlank()) {
                java.util.Set<Long> idsCupon = detalles.stream().map(DetalleVentaDTO::getProductoId).collect(java.util.stream.Collectors.toSet());
                cuponUsado = cuponConvenioService.validar(codigoCupon, idsCupon);
                tipoDescuento = "PORCENTAJE";
                valorDescuento = cuponUsado.getPorcentaje();
            }
            
            Long cotizacionId = null;
            if (data.get("cotizacionId") != null && !data.get("cotizacionId").toString().isBlank()) {
                cotizacionId = Long.valueOf(data.get("cotizacionId").toString());
                cotizacionService.buscarActivaVigente(cotizacionId);
            }

            Venta venta = ventaService.registrarVentaCompleta(usuario, serieId, documentoCliente, nombreCliente,
                    formaPago, detalles, tipoDescuento, valorDescuento, caja);
            if (cuponUsado != null) cuponConvenioService.registrarUso(cuponUsado);
            venta.setCajaSesion(caja);
            venta.setVendedor(vendedor);
            if (metodoPago != null && !metodoPago.isBlank()) {
                venta.setMetodoPago(metodoPago);
            }
            if ("EFECTIVO".equals(metodoPago) && montoRecibido != null) {
                double montoPagadoHoy = "CREDITO".equals(formaPago) ? pagoInicial : venta.getTotal();
                if (montoRecibido < montoPagadoHoy) {
                    throw new IllegalArgumentException("El monto recibido en efectivo es insuficiente");
                }
                venta.setMontoRecibido(montoRecibido);
                venta.setVuelto(Math.round((montoRecibido - montoPagadoHoy) * 100.0) / 100.0);
            }
            venta.setNota(data.get("nota") != null ? data.get("nota").toString() : null);
            if (cotizacionId != null) {
                venta.setCotizacionId(cotizacionId);
                cotizacionService.marcarConvertida(cotizacionId);
            }
            ventaService.actualizarVenta(venta);
            
            // Si es crédito, registrar el crédito
            if ("CREDITO".equals(formaPago)) {
                if (pagoInicial < 0 || pagoInicial > venta.getTotal()) throw new IllegalArgumentException("Pago inicial invalido");
                ventaCreditoService.registrarCredito(venta, pagoInicial, metodoPago, numeroCuotas, intervaloPago, venta.getTotal());
            }
            
            respuesta.put("status", "success");
            respuesta.put("ventaId", venta.getId());
            respuesta.put("numeroDocumento", venta.getNumeroDocumento());
            
        } catch (Exception e) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            e.printStackTrace();
            respuesta.put("status", "error");
            respuesta.put("message", e.getMessage());
        }
        return respuesta;
    }
    
    // ========== API PARA OBTENER DETALLE DE VENTA ==========
    
    @GetMapping("/detalle/{id}")
    @ResponseBody
    public Map<String, Object> obtenerDetalleVenta(@PathVariable Long id) {
        Map<String, Object> respuesta = new HashMap<>();
        try {
            System.out.println("=== BUSCANDO DETALLE DE VENTA ID: " + id + " ===");
            
            Venta venta = ventaService.buscarPorId(id);
            if (venta == null) {
                System.err.println("ERROR: Venta no encontrada con ID: " + id);
                respuesta.put("status", "error");
                respuesta.put("message", "Venta no encontrada con ID: " + id);
                return respuesta;
            }
            
            System.out.println("Venta encontrada: ID=" + venta.getId() + ", Total=" + venta.getTotal());
            
            List<VentaDetalle> detalles = ventaService.obtenerDetallesPorVenta(venta);
            System.out.println("Detalles encontrados: " + (detalles != null ? detalles.size() : 0));
            
            VentaCredito credito = null;
            if ("CREDITO".equals(venta.getFormaPago())) {
                credito = ventaCreditoService.buscarPorVenta(venta);
                System.out.println("Crédito encontrado: " + (credito != null ? "Sí" : "No"));
            }
            
            // Retornar datos simples para evitar problemas de serialización
            Map<String, Object> ventaMap = new HashMap<>();
            ventaMap.put("id", venta.getId());
            ventaMap.put("numeroDocumento", venta.getNumeroDocumento());
            ventaMap.put("fecha", venta.getFecha());
            ventaMap.put("hora", venta.getHora());
            ventaMap.put("nombreCliente", venta.getNombreCliente());
            ventaMap.put("documentoCliente", venta.getDocumentoCliente());
            ventaMap.put("total", venta.getTotal());
            ventaMap.put("subtotal", venta.getSubtotal());
            ventaMap.put("descuento", venta.getDescuento());
            ventaMap.put("tipoDescuento", venta.getTipoDescuento());
            ventaMap.put("deuda", venta.getDeuda());
            ventaMap.put("formaPago", venta.getFormaPago());
            ventaMap.put("metodoPago", venta.getMetodoPago());
            ventaMap.put("montoRecibido", venta.getMontoRecibido());
            ventaMap.put("vuelto", venta.getVuelto());
            ventaMap.put("nota", venta.getNota());
            ventaMap.put("estado", venta.getEstado());
            Cliente clienteVenta = venta.getDocumentoCliente() != null && !venta.getDocumentoCliente().isBlank()
                    ? clienteService.buscarPorDocumento(venta.getDocumentoCliente())
                    : null;
            ventaMap.put("correoCliente", clienteVenta != null ? clienteVenta.getCorreo() : null);
            ventaMap.put("celularCliente", clienteVenta != null ? clienteVenta.getCelular() : null);
            ventaMap.put("cotizacionId", venta.getCotizacionId());
            if (venta.getUsuario() != null) {
                Map<String, Object> usuarioMap = new HashMap<>();
                usuarioMap.put("nombre", venta.getUsuario().getNombre());
                usuarioMap.put("usuario", venta.getUsuario().getUsuario());
                ventaMap.put("usuario", usuarioMap);
            }
            
            List<Map<String, Object>> detallesMap = new ArrayList<>();
            if (detalles != null) {
                for (VentaDetalle detalle : detalles) {
                    Map<String, Object> detalleMap = new HashMap<>();
                    detalleMap.put("id", detalle.getId());
                    detalleMap.put("cantidad", detalle.getCantidad());
                    detalleMap.put("precioUnitario", detalle.getPrecioUnitario());
                    detalleMap.put("subtotal", detalle.getSubtotal());
                    if (detalle.getProducto() != null) {
                        detalleMap.put("nombreProducto", detalle.getProducto().getNombre());
                        detalleMap.put("productoId", detalle.getProducto().getId());
                    }
                    detallesMap.add(detalleMap);
                }
            }
            
            respuesta.put("status", "success");
            respuesta.put("venta", ventaMap);
            respuesta.put("detalles", detallesMap);
            if (credito != null) {
                Map<String, Object> creditoMap = new HashMap<>();
                creditoMap.put("id", credito.getId());
                creditoMap.put("pagoInicial", credito.getPagoInicial());
                creditoMap.put("metodoPagoInicial", credito.getMetodoPagoInicial());
                creditoMap.put("numeroCuotas", credito.getNumeroCuotas());
                creditoMap.put("estado", credito.getEstado());
                creditoMap.put("deudaRestante", credito.getDeudaRestante());
                respuesta.put("credito", creditoMap);
                respuesta.put("cuotas",
                        mapearCuotas(ventaCreditoService.obtenerCuotasPorVentaCredito(credito)));
            }
            
            System.out.println("Respuesta generada exitosamente");
            
        } catch (Exception e) {
            System.err.println("ERROR EN obtenerDetalleVenta: " + e.getMessage());
            e.printStackTrace();
            respuesta.put("status", "error");
            respuesta.put("message", e.getMessage());
        }
        return respuesta;
    }
    
    // ========== API PARA OBTENER CUOTAS ==========
    
    @GetMapping("/ticket/{id}")
    public ResponseEntity<byte[]> generarTicket(@PathVariable Long id) {
        try {
            System.out.println("=== GENERANDO TICKET PARA VENTA ID: " + id + " ===");
            
            Venta venta = ventaService.buscarPorId(id);
            if (venta == null) {
                System.err.println("ERROR: Venta no encontrada");
                return ResponseEntity.notFound().build();
            }
            
            List<VentaDetalle> detalles = ventaService.obtenerDetallesPorVenta(venta);
            System.out.println("Detalles encontrados: " + (detalles != null ? detalles.size() : 0));
            
            byte[] pdfBytes = pdfService.generarFacturaVenta(venta, detalles);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            String filename = "ticket_venta_" + venta.getNumeroDocumento() + ".pdf";
            headers.setContentDisposition(ContentDisposition.inline().filename(filename).build());
            headers.setCacheControl("no-store, no-cache, must-revalidate, max-age=0");
            
            System.out.println("PDF generado exitosamente: " + filename);
            return ResponseEntity.ok().headers(headers).body(pdfBytes);
            
        } catch (Exception e) {
            System.err.println("ERROR AL GENERAR TICKET: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/enviar-comprobante/{id}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> enviarComprobante(@PathVariable Long id,
                                                                  @RequestBody Map<String, String> data,
                                                                  HttpSession session) {
        try {
            if (session.getAttribute("usuarioLogeado") == null) {
                return ResponseEntity.status(401).body(Map.of("status", "error", "message", "La sesión ha expirado"));
            }
            Venta venta = ventaService.buscarPorId(id);
            if (venta == null) throw new IllegalArgumentException("Venta no encontrada");
            byte[] pdf = pdfService.generarFacturaVenta(venta, ventaService.obtenerDetallesPorVenta(venta));
            String archivo = "comprobante_" + venta.getNumeroDocumento() + ".pdf";
            correoService.enviarPdf(data.get("correo"), "Comprobante " + venta.getNumeroDocumento(),
                    "Adjuntamos su comprobante de venta.", archivo, pdf);
            return ResponseEntity.ok(Map.of("status", "success"));
        } catch (Exception e) {
            System.err.println("ERROR AL ENVIAR COMPROBANTE: " + e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("status", "error", "message", mensajeCorreo(e)));
        }
    }

    private List<Map<String, Object>> mapearCuotas(List<Cuota> cuotas) {
        List<Map<String, Object>> cuotasMap = new ArrayList<>();
        if (cuotas == null) {
            return cuotasMap;
        }

        for (Cuota cuota : cuotas) {
            Map<String, Object> cuotaMap = new HashMap<>();
            cuotaMap.put("id", cuota.getId());
            cuotaMap.put("numeroCuota", cuota.getNumeroCuota());
            cuotaMap.put("monto", cuota.getMonto());
            cuotaMap.put("estado", cuota.getEstado());
            cuotaMap.put("fechaVencimiento", cuota.getFechaVencimiento());
            cuotaMap.put("fechaPago", cuota.getFechaPago());
            cuotaMap.put("medioPago", cuota.getMedioPago());
            cuotasMap.add(cuotaMap);
        }
        return cuotasMap;
    }

    private String mensajeCorreo(Exception e) {
        String mensaje = e.getMessage();
        if (mensaje == null || mensaje.isBlank()) return "No se pudo enviar el correo";
        if (mensaje.toLowerCase().contains("authentication") || mensaje.toLowerCase().contains("535")) {
            return "El servidor rechazó las credenciales SMTP. Verifica MAIL_USERNAME y MAIL_PASSWORD.";
        }
        if (mensaje.toLowerCase().contains("connect") || mensaje.toLowerCase().contains("timeout")) {
            return "No se pudo conectar al servidor SMTP. Verifica host, puerto y conexión.";
        }
        return mensaje;
    }
    
    // ========== VENTA LEGACY ==========
    
    @PostMapping("/procesar-automatica")
    @ResponseBody
    public Map<String, Object> procesarVentaAutomatica(
            @RequestParam String tipoComprobante,
            @RequestParam String clienteDocumento,
            @RequestParam String clienteNombre,
            @RequestParam Long[] productoIds,
            @RequestParam Integer[] cantidades,
            HttpSession session) {
        
        Map<String, Object> respuesta = new HashMap<>();
        
        try {
            Usuario usuario = (Usuario) session.getAttribute("usuarioLogeado");
            if (usuario == null) {
                respuesta.put("status", "error");
                respuesta.put("message", "Usuario no autenticado");
                return respuesta;
            }
            if (!PermissionUtil.puedeCrear(session, OPCION_NUEVA_VENTA)) {
                respuesta.put("status", "error");
                respuesta.put("message", "No tienes permiso para registrar ventas");
                return respuesta;
            }
            
            throw new IllegalArgumentException("Utiliza Nueva Venta para registrar la caja y el vendedor");
            
        } catch (Exception e) {
            e.printStackTrace();
            respuesta.put("status", "error");
            respuesta.put("message", e.getMessage());
        }
        
        return respuesta;
    }
    
    // ========== EDITAR VENTA ==========
    
    @GetMapping("/editar/{id}")
    public String editarVenta(@PathVariable Long id, HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        try {
            if (session.getAttribute("usuarioLogeado") == null) {
                return "redirect:/login";
            }
            if (!PermissionUtil.puedeVer(session, OPCION_HISTORIAL_VENTAS)) {
                return "redirect:/?error=sinPermiso";
            }
            
            Venta venta = ventaService.buscarPorId(id);
            if (venta == null) {
                redirectAttributes.addFlashAttribute("error", "Venta no encontrada");
                return "redirect:/ventas/listar";
            }
            
            List<VentaDetalle> detalles = ventaService.obtenerDetallesPorVenta(venta);
            List<Cliente> clientes = clienteService.listarTodos();
            List<Producto> productos = productoService.listarTodos();
            
            model.addAttribute("venta", venta);
            model.addAttribute("detalles", detalles);
            model.addAttribute("clientes", clientes);
            model.addAttribute("productos", productos);
            
            return "venta-editar";
        } catch (Exception e) {
            System.err.println("ERROR AL EDITAR VENTA: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Error al cargar la venta");
            return "redirect:/ventas/listar";
        }
    }
    
}
