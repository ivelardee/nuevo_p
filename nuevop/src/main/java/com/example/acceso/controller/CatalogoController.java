package com.example.acceso.controller;

import com.example.acceso.model.Categoria;
import com.example.acceso.model.Pedido;
import com.example.acceso.model.Producto;
import com.example.acceso.model.Usuario;
import com.example.acceso.service.CategoriaService;
import com.example.acceso.service.MercadoPagoService;
import com.example.acceso.service.LogoConfigService;
import com.example.acceso.service.PedidoService;
import com.example.acceso.service.ProductoService;
import com.example.acceso.service.PromocionService;
import com.example.acceso.service.SliderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.ResponseEntity;
import jakarta.servlet.http.HttpSession;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
public class CatalogoController {
    @org.springframework.beans.factory.annotation.Value("${file.upload-dir-pagos:imagenes/pagos/}") private String uploadDirPagos;
    private static final Logger logger = LoggerFactory.getLogger(CatalogoController.class);

    private final ProductoService productoService;
    private final CategoriaService categoriaService;
    private final SliderService sliderService;
    private final LogoConfigService logoConfigService;
    private final PromocionService promocionService;
    private final PedidoService pedidoService;
    private final MercadoPagoService mercadoPago;

    public CatalogoController(ProductoService productoService,
                              CategoriaService categoriaService,
                              SliderService sliderService,
                              LogoConfigService logoConfigService,
                              PromocionService promocionService,
                              PedidoService pedidoService, MercadoPagoService mercadoPago) {
        this.productoService = productoService;
        this.categoriaService = categoriaService;
        this.sliderService = sliderService;
        this.logoConfigService = logoConfigService;
        this.promocionService = promocionService;
        this.pedidoService = pedidoService;
        this.mercadoPago = mercadoPago;
    }

    @GetMapping("/catalogo")
    public String catalogo(Model model, HttpSession session) {
        List<Producto> productos = productoService.listarActivos();
        productos.forEach(this::decorarPromocion);
        List<Categoria> categorias = categoriaService.listarTodas().stream()
                .filter(categoria -> Boolean.TRUE.equals(categoria.getActivo()))
                .sorted(Comparator.comparing(Categoria::getNombre, String.CASE_INSENSITIVE_ORDER))
                .toList();

        double precioMaximo = productos.stream()
                .map(p -> p.getPrecioPromocional() != null ? p.getPrecioPromocional() : p.getPrecio())
                .filter(precio -> precio != null)
                .max(Double::compareTo)
                .orElse(0.0);

        model.addAttribute("logoConfig", logoConfigService.obtenerConfig());
        model.addAttribute("sliders", sliderService.listarActivos());
        model.addAttribute("productos", productos);
        model.addAttribute("categorias", categorias);
        model.addAttribute("precioMaximo", Math.ceil(precioMaximo));
        boolean autenticado = autenticado(session);
        model.addAttribute("catalogoAutenticado", autenticado);
        model.addAttribute("carritoCantidad", carrito(session).values().stream().mapToInt(Integer::intValue).sum());
        model.addAttribute("favoritosIds", favoritos(session));
        return "catalogo";
    }

    @GetMapping("/catalogo/estado")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> estado(HttpSession session) {
        return ResponseEntity.ok(resumen(session));
    }

    @GetMapping("/checkout")
    public String checkout(Model model, HttpSession session) {
        if (!autenticado(session)) {
            return "redirect:/login?redirect=/checkout";
        }
        Map<String, Object> resumen = resumen(session);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) resumen.get("carrito");
        if (items == null || items.isEmpty()) {
            return "redirect:/catalogo";
        }
        model.addAttribute("logoConfig", logoConfigService.obtenerConfig());
        model.addAttribute("carrito", items);
        model.addAttribute("carritoCantidad", resumen.get("carritoCantidad"));
        model.addAttribute("total", resumen.get("total"));
        model.addAttribute("envio", 0.0);
        model.addAttribute("mercadopagoDisponible", mercadoPago.habilitado());
        synchronized(session) {
            if(session.getAttribute("mpCsrf")==null) session.setAttribute("mpCsrf",UUID.randomUUID().toString());
        }
        model.addAttribute("mpCsrf",session.getAttribute("mpCsrf"));
        return "pago-mercadopago";
    }

    @PostMapping("/catalogo/carrito/agregar/{productoId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> agregarCarrito(@PathVariable Long productoId, HttpSession session) {
        Producto producto = productoService.buscarPorId(productoId);
        if (producto == null || producto.getEstado() == null || producto.getEstado() != 1) {
            return ResponseEntity.badRequest().body(Map.of("status", "error", "message", "Producto no disponible."));
        }
        Map<Long, Integer> carrito = carrito(session);
        int cantidad = carrito.getOrDefault(productoId, 0) + 1;
        if (producto.getStock() == null || cantidad > producto.getStock()) {
            return ResponseEntity.badRequest().body(Map.of("status", "error", "message", "No hay stock suficiente."));
        }
        carrito.put(productoId, cantidad);
        return ResponseEntity.ok(resumen(session));
    }

    @PostMapping("/catalogo/carrito/eliminar/{productoId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> eliminarCarrito(@PathVariable Long productoId, HttpSession session) {
        carrito(session).remove(productoId);
        return ResponseEntity.ok(resumen(session));
    }

    @PostMapping("/catalogo/favoritos/{productoId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> alternarFavorito(@PathVariable Long productoId, HttpSession session) {
        if (productoService.buscarPorId(productoId) == null) {
            return ResponseEntity.badRequest().body(Map.of("status", "error", "message", "Producto no encontrado."));
        }
        Set<Long> favoritos = favoritos(session);
        boolean agregado = favoritos.add(productoId);
        if (!agregado) favoritos.remove(productoId);
        Map<String, Object> respuesta = new LinkedHashMap<>(resumen(session));
        respuesta.put("favorito", agregado);
        return ResponseEntity.ok(respuesta);
    }

    @PostMapping("/catalogo/pedido")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> crearPedido(@RequestParam String tipoEntrega,
                                                           @RequestParam String metodoPago,
                                                           @RequestParam(required = false) String direccionEntrega,
                                                           @RequestParam(required = false) String codigoOperacion,
                                                           @RequestParam(required = false) MultipartFile capturaPago,
                                                           @RequestParam(required = false) String nota,
                                                           HttpSession session) {
        Usuario usuario = (Usuario) session.getAttribute("usuarioLogeado");
        if (usuario == null) {
            return ResponseEntity.status(401).body(Map.of("status", "login_required", "message", "Inicia sesion para crear tu pedido."));
        }
        try {
            boolean prueba = MercadoPagoService.esMercadoPago(metodoPago.trim());
            if (prueba) { mercadoPago.exigirConfiguracion(); codigoOperacion = null; }
            String rutaCaptura = prueba ? null : guardarCapturaPago(capturaPago);
            Pedido pedido = pedidoService.crearPedido(usuario, carrito(session), tipoEntrega, metodoPago, direccionEntrega, nota, codigoOperacion, rutaCaptura);
            carrito(session).clear();
            Map<String, Object> respuesta = new LinkedHashMap<>(resumen(session));
            respuesta.put("pedidoId", pedido.getId());
            if (prueba) respuesta.put("pagoUrl", "/mis-pedidos/" + pedido.getId() + "/mercadopago");
            respuesta.put("message", "Pedido registrado correctamente.");
            return ResponseEntity.ok(respuesta);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("status", "error", "message", e.getMessage()));
        } catch (DataIntegrityViolationException e) {
            logger.error("No se pudo registrar el pedido por integridad de datos", e);
            return ResponseEntity.badRequest().body(Map.of(
                    "status", "error",
                    "message", "No se pudo registrar el pedido por un problema con los datos guardados. Revisa que la base de datos tenga las tablas y columnas de pedidos actualizadas."
            ));
        } catch (Exception e) {
            logger.error("No se pudo registrar el pedido", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "status", "error",
                    "message", "No se pudo registrar el pedido. Detalle tecnico: " + e.getClass().getSimpleName()
            ));
        }
    }

    private String guardarCapturaPago(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            return null;
        }
        String contentType = archivo.getContentType();
        if (contentType == null || !contentType.toLowerCase().startsWith("image/")) {
            throw new IllegalArgumentException("La captura del pago debe ser una imagen.");
        }
        try {
            String original = archivo.getOriginalFilename() != null ? archivo.getOriginalFilename() : "captura";
            String extension = "";
            int punto = original.lastIndexOf('.');
            if (punto >= 0 && punto < original.length() - 1) {
                extension = original.substring(punto).replaceAll("[^A-Za-z0-9.]", "");
            }
            if (extension.isBlank()) {
                extension = ".jpg";
            }
            Path carpeta = Paths.get(uploadDirPagos).toAbsolutePath().normalize();
            Files.createDirectories(carpeta);
            String nombreArchivo = UUID.randomUUID() + extension.toLowerCase();
            Path destino = carpeta.resolve(nombreArchivo).normalize();
            if (!destino.startsWith(carpeta)) {
                throw new IllegalArgumentException("Nombre de archivo invalido.");
            }
            archivo.transferTo(destino.toFile());
            return "/imagenes/pagos/" + nombreArchivo;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("No se pudo guardar la captura del pago.");
        }
    }

    private boolean autenticado(HttpSession session) {
        return session.getAttribute("usuarioLogeado") != null;
    }

    @SuppressWarnings("unchecked")
    private Map<Long, Integer> carrito(HttpSession session) {
        Object actual = session.getAttribute("catalogoCarrito");
        if (actual instanceof Map<?, ?>) return (Map<Long, Integer>) actual;
        Map<Long, Integer> nuevo = new LinkedHashMap<>();
        session.setAttribute("catalogoCarrito", nuevo);
        return nuevo;
    }

    @SuppressWarnings("unchecked")
    private Set<Long> favoritos(HttpSession session) {
        Object actual = session.getAttribute("catalogoFavoritos");
        if (actual instanceof Set<?>) return (Set<Long>) actual;
        Set<Long> nuevo = new LinkedHashSet<>();
        session.setAttribute("catalogoFavoritos", nuevo);
        return nuevo;
    }

    private Map<String, Object> resumen(HttpSession session) {
        List<Map<String, Object>> itemsCarrito = new ArrayList<>();
        Map<Long, Integer> carrito = carrito(session);
        Set<Long> favoritos = favoritos(session);
        Set<Long> ids = new LinkedHashSet<>(carrito.keySet());
        ids.addAll(favoritos);
        Map<Long, Producto> productos = productoService.buscarPorIds(ids).stream()
                .filter(p -> p.getEstado() != null && p.getEstado() == 1)
                .collect(Collectors.toMap(Producto::getId, Function.identity()));
        carrito.keySet().removeIf(id -> !productos.containsKey(id));
        favoritos.removeIf(id -> !productos.containsKey(id));

        double total = 0;
        for (Map.Entry<Long, Integer> item : carrito.entrySet()) {
            Producto producto = productos.get(item.getKey());
            decorarPromocion(producto);
            double subtotal = com.example.acceso.util.PrecioCantidad.total(producto,item.getValue(),producto.getPrecioPromocional() != null ? producto.getPrecioPromocional() : 0);
            total += subtotal;
            Map<String, Object> itemCarrito = new LinkedHashMap<>();
            itemCarrito.put("id", producto.getId());
            itemCarrito.put("nombre", nombreProducto(producto));
            itemCarrito.put("cantidad", item.getValue());
            itemCarrito.put("precio", producto.getPrecioPromocional() != null ? producto.getPrecioPromocional() : 0);
            itemCarrito.put("subtotal", subtotal);
            itemCarrito.put("ofertaCantidad",producto.getOfertaCantidad());itemCarrito.put("ofertaPrecio",producto.getOfertaPrecio());
            String imagen = producto.getImagenPrincipal();
            itemCarrito.put("imagen", imagen != null && !imagen.isBlank() ? imagen : "/imagenes/productos/default.png");
            itemsCarrito.add(itemCarrito);
        }
        List<Map<String, Object>> itemsFavoritos = favoritos.stream()
                .map(productos::get)
                .map(this::favoritoResumen)
                .toList();
        Map<String, Object> resultado = new LinkedHashMap<>();
        resultado.put("status", "success");
        resultado.put("carritoCantidad", carrito.values().stream().mapToInt(Integer::intValue).sum());
        resultado.put("carrito", itemsCarrito);
        resultado.put("total", total);
        resultado.put("favoritos", itemsFavoritos);
        resultado.put("favoritosIds", favoritos);
        return resultado;
    }

    private Map<String, Object> favoritoResumen(Producto producto) {
        Map<String, Object> favorito = new LinkedHashMap<>();
        favorito.put("id", producto.getId());
        favorito.put("nombre", nombreProducto(producto));
        decorarPromocion(producto);
        favorito.put("precio", producto.getPrecioPromocional() != null ? producto.getPrecioPromocional() : 0);
        String imagen = producto.getImagenPrincipal();
        favorito.put("imagen", imagen != null && !imagen.isBlank() ? imagen : "/imagenes/productos/default.png");
        return favorito;
    }

    private String nombreProducto(Producto producto) {
        return producto.getNombre() != null && !producto.getNombre().isBlank()
                ? producto.getNombre()
                : "Producto";
    }

    private void decorarPromocion(Producto producto) {
        var promocion = promocionService.promocionPara(producto);
        if (promocion == null) {
            producto.setPrecioPromocional(producto.getPrecio());
            producto.setPorcentajePromocion(0.0);
            producto.setNombrePromocion(null);
            return;
        }
        producto.setPrecioPromocional(promocionService.precioPromocional(producto));
        producto.setPorcentajePromocion(promocion.getPorcentaje());
        producto.setNombrePromocion(promocion.getNombre());
    }
}
