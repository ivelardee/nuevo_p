package com.example.acceso.config;

import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import java.util.*;

/** Segunda barrera para APIs y pantallas; las reglas de propiedad y sede siguen en sus servicios. */
@Component
public class PermisosModuloInterceptor implements HandlerInterceptor {
    private static final Map<String, String> MODULOS = Map.ofEntries(
        Map.entry("ProductoController", "Gestión de Productos"), Map.entry("CategoriaController", "Gestión de Categorías"),
        Map.entry("ClienteController", "Gestión de Clientes"), Map.entry("UsuarioController", "Gestión de Usuarios"),
        Map.entry("PerfilController", "Gestión de Perfiles"), Map.entry("ProveedorController", "Gestion de Proveedores"),
        Map.entry("PromocionController", "Descuentos y Promociones"), Map.entry("PedidoController", "Pedidos"),
        Map.entry("VerificacionPagoController", "Verificacion de Pagos"), Map.entry("ConfiguracionController", "Gestión Slider y Logo"),
        Map.entry("InventarioController", "Gestión de Productos"), Map.entry("UbicacionInventarioController", "Gestión de Productos"),
        Map.entry("ProduccionController", "Gestión de Productos"), Map.entry("TrabajadorController", "Gestión de Usuarios"),
        Map.entry("CotizacionController", "Cotizaciones"), Map.entry("CobranzaController", "Historial de Ventas"),
        Map.entry("VentaController", "Historial de Ventas"), Map.entry("CajaController", "Nueva Venta"),
        Map.entry("HistorialCajaController", "Historial de Ventas"), Map.entry("ReporteVentasController", "Historial de Ventas"),
        Map.entry("ReporteTiendaController", "Historial de Ventas"));

    @Override public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod method)) return true;
        String controller = method.getBeanType().getSimpleName(), operation = method.getMethod().getName();
        String modulo = MODULOS.get(controller);
        if (controller.equals("DashboardController") && operation.startsWith("reportes")) modulo = "Historial de Ventas";
        if (modulo == null) return true; // Publico, cuenta propia y Operacion tienen sus propias barreras.
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("usuarioLogeado") == null) { response.sendError(401); return false; }
        boolean lectura = Set.of("GET", "HEAD", "OPTIONS").contains(request.getMethod());
        boolean permitido;
        if (controller.equals("VentaController") && Set.of("nuevaVenta", "pagoVenta", "obtenerSeriesComprobante", "buscarCliente", "buscarClienteBD", "validarStock", "guardarVenta", "procesarVentaAutomatica").contains(operation)) {
            permitido = PermissionUtil.puedeCrear(session, "Nueva Venta");
        } else if (controller.equals("ProductoController") && operation.equals("listarAPI")) {
            permitido = PermissionUtil.puedeVer(session, modulo) || PermissionUtil.puedeCrear(session, "Nueva Venta") || PermissionUtil.puedeCrear(session, "Cotizaciones");
        } else if (controller.equals("PromocionController") && operation.equals("validarClave")) {
            permitido = PermissionUtil.puedeCrear(session, "Nueva Venta");
        } else if (controller.equals("CajaController")) {
            permitido = PermissionUtil.puedeCrear(session, "Nueva Venta");
        } else if (lectura && controller.equals("DashboardController")) {
            permitido = PermissionUtil.puedeVer(session, modulo) || PermissionUtil.puedeVer(session, "Gestión de Productos");
        } else if (lectura && controller.equals("CotizacionController") && Set.of("detalle", "activas", "cargar").contains(operation)) {
            permitido = PermissionUtil.puedeVer(session, modulo) || PermissionUtil.puedeCrear(session, "Nueva Venta");
        } else if (lectura && Set.of("VentaController", "HistorialCajaController", "ReporteTiendaController").contains(controller)) {
            permitido = PermissionUtil.puedeVer(session, modulo) || PermissionUtil.puedeVer(session, "Nueva Venta");
        } else if (lectura && controller.equals("ReporteVentasController") && "movimientos".equals(request.getParameter("vista"))) {
            permitido = PermissionUtil.puedeVer(session, "Gestión de Productos");
        } else if (lectura && controller.equals("ClienteController") && operation.equals("buscarDocumento")) {
            permitido = PermissionUtil.puedeCrear(session, modulo) || PermissionUtil.puedeEditar(session, modulo);
        } else if (lectura) {
            permitido = PermissionUtil.puedeVer(session, modulo);
        } else if (operation.toLowerCase(Locale.ROOT).contains("eliminar")) {
            permitido = PermissionUtil.puedeEliminar(session, modulo);
        } else if (operation.startsWith("guardar")) {
            // El controlador distingue alta/edicion usando la entidad enlazada, no un ID sin validar.
            permitido = PermissionUtil.puedeCrear(session, modulo) || PermissionUtil.puedeEditar(session, modulo);
        } else if (Set.of("registrarCompra", "crear").contains(operation)) {
            permitido = PermissionUtil.puedeCrear(session, modulo);
        } else {
            permitido = PermissionUtil.puedeEditar(session, modulo);
        }
        if (!permitido) { response.sendError(403, "No tienes permiso para esta operación."); return false; }
        return true;
    }
}
