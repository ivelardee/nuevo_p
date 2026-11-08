package com.example.acceso.controller;

import com.example.acceso.model.Categoria;
import com.example.acceso.model.Permiso;
import com.example.acceso.model.Producto;
import com.example.acceso.model.Promocion;
import com.example.acceso.model.ProductoImagen;
import com.example.acceso.model.Proveedor;
import com.example.acceso.model.Usuario;
import com.example.acceso.model.Venta;
import com.example.acceso.model.VentaDetalle;
import com.example.acceso.repository.VentaDetalleRepository;
import com.example.acceso.repository.VentaRepository;
import com.example.acceso.service.CategoriaService;
import com.example.acceso.service.InventarioService;
import com.example.acceso.service.ProductoService;
import com.example.acceso.service.PromocionService;
import com.example.acceso.service.ProveedorService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/productos")
public class ProductoController {

    @Autowired
    private ProductoService productoService;
    @Autowired private com.example.acceso.service.EtiquetaProductoService etiquetas;

    @Autowired
    private CategoriaService categoriaService;

    @Autowired
    private InventarioService inventarioService;

    @Autowired
    private PromocionService promocionService;

    @Autowired
    private ProveedorService proveedorService;

    @Autowired
    private VentaDetalleRepository ventaDetalleRepository;

    @Autowired
    private VentaRepository ventaRepository;

    @Value("${file.upload-dir-productos}")
    private String uploadDirProductos;

    private static final String OPCION_PRODUCTOS = "Gestion de Productos";
    private static final long MAX_IMAGEN_BYTES = 5 * 1024 * 1024;

    private boolean tienePermiso(HttpSession session, String tipoPermiso) {
        Object usuarioObj = session.getAttribute("usuarioLogeado");
        if (usuarioObj instanceof Usuario usuario
                && usuario.getPerfil() != null
                && "administrador".equalsIgnoreCase(usuario.getPerfil().getNombre())) {
            return true;
        }
        Object permisosObj = session.getAttribute("misPermisos");
        if (!(permisosObj instanceof java.util.List<?>)) {
            return false;
        }
        @SuppressWarnings("unchecked")
        java.util.List<Permiso> permisos = (java.util.List<Permiso>) permisosObj;
        for (Permiso permiso : permisos) {
            if (permiso.getOpcion() != null && esOpcionProductos(permiso.getOpcion().getNombre())) {
                return switch (tipoPermiso) {
                    case "ver" -> permiso.isPuedeVer();
                    case "crear" -> permiso.isPuedeCrear();
                    case "editar" -> permiso.isPuedeEditar();
                    case "eliminar" -> permiso.isPuedeEliminar();
                    default -> false;
                };
            }
        }
        return false;
    }

    private boolean esOpcionProductos(String nombreOpcion) {
        return OPCION_PRODUCTOS.equals(nombreOpcion)
                || "Gestión de Productos".equals(nombreOpcion)
                || "GestiÃ³n de Productos".equals(nombreOpcion);
    }

    private void agregarPermisosProducto(Model model, HttpSession session) {
        model.addAttribute("permisoProductoVer", tienePermiso(session, "ver"));
        model.addAttribute("permisoProductoCrear", tienePermiso(session, "crear"));
        model.addAttribute("permisoProductoEditar", tienePermiso(session, "editar"));
        model.addAttribute("permisoProductoEliminar", tienePermiso(session, "eliminar"));
    }

    @GetMapping("/listar")
    public String listar(@RequestParam(required = false) Long proveedorId,
                         @RequestParam(name = "nuevo", defaultValue = "false") boolean abrirNuevo,
                         Model model, HttpSession session) {
        List<Producto> productos = productoService.listarTodos().stream()
                .filter(p -> proveedorId == null || (p.getProveedor() != null && proveedorId.equals(p.getProveedor().getId())))
                .toList();
        Proveedor proveedorContexto = proveedorId != null ? proveedorService.buscar(proveedorId) : null;

        model.addAttribute("productos", productos);
        model.addAttribute("categorias", categoriaService.listarTodas());
        model.addAttribute("proveedores", proveedorService.listar());
        model.addAttribute("historial", inventarioService.obtenerHistorialIngresos());
        model.addAttribute("proveedorContexto", proveedorContexto);
        model.addAttribute("abrirNuevoProducto", abrirNuevo);
        agregarPermisosProducto(model, session);

        if (!model.containsAttribute("formProducto")) {
            Producto nuevo = new Producto();
            nuevo.setCategoria(new Categoria());
            nuevo.setProveedor(proveedorContexto != null ? proveedorContexto : new Proveedor());
            model.addAttribute("formProducto", nuevo);
        }
        return "productos";
    }

    @GetMapping("/api/listar")
    @ResponseBody
    public ResponseEntity<?> listarAPI() {
        try {
            List<Map<String, Object>> resultado = productoService.listarTodos().stream().map(p -> {
                Map<String, Object> map = new HashMap<>();
                map.put("id", p.getId());
                map.put("nombre", p.getNombre());
                map.put("descripcion", p.getDescripcion());
                map.put("precio", p.getPrecio());
                map.put("unidadMaster", p.getUnidadMaster());
                map.put("marca", p.getMarca());
                map.put("codigoBarras", p.getCodigoBarras());
                map.put("ofertaCantidad", p.getOfertaCantidad());map.put("ofertaPrecio", p.getOfertaPrecio());
                map.put("imagen", p.getImagenPrincipal());
                map.put("categoria", p.getCategoria() == null ? "" : p.getCategoria().getNombre());
                map.put("unidadMedida", p.getUnidadMedida());
                map.put("costoFicha", p.getCostoFicha());
                Promocion promocion = promocionService.promocionPara(p);
                map.put("precioPromocional", promocion != null ? promocionService.precioPromocional(p) : p.getPrecio());
                map.put("porcentajePromocion", promocion != null ? promocion.getPorcentaje() : 0);
                map.put("nombrePromocion", promocion != null ? promocion.getNombre() : null);
                map.put("stock", p.getStock());
                map.put("stockMinimo", p.getStockMinimo());
                map.put("estado", p.getEstado());
                map.put("categoriaId", p.getCategoria() != null ? p.getCategoria().getId() : null);
                map.put("proveedorId", p.getProveedor() != null ? p.getProveedor().getId() : null);
                return map;
            }).collect(Collectors.toList());

            return ResponseEntity.ok(resultado);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error al cargar productos: " + e.getMessage());
        }
    }

    @GetMapping("/{id}/etiqueta")
    public ResponseEntity<byte[]> descargarEtiqueta(@PathVariable Long id,
            @RequestParam(defaultValue="true") boolean descargar,HttpSession session) {
        if(!tienePermiso(session,"ver")) return ResponseEntity.status(403).build();
        Producto producto=productoService.buscarPorId(id);
        if(producto==null || Integer.valueOf(2).equals(producto.getEstado())) return ResponseEntity.notFound().build();
        return etiqueta(producto,descargar);
    }
    @PostMapping("/{id}/etiqueta")
    public ResponseEntity<byte[]> generarEtiqueta(@PathVariable Long id,HttpSession session) {
        if(!tienePermiso(session,"editar")) return ResponseEntity.status(403).build();
        try { return etiqueta(productoService.asegurarCodigo(id),true); }
        catch(IllegalArgumentException ex) { return ResponseEntity.badRequest().contentType(org.springframework.http.MediaType.TEXT_PLAIN)
            .body(ex.getMessage().getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
    }
    private ResponseEntity<byte[]> etiqueta(Producto producto,boolean descargar) {
        try { return ResponseEntity.ok().contentType(org.springframework.http.MediaType.APPLICATION_PDF)
            .header("Cache-Control","no-store")
            .header("Content-Disposition",(descargar?"attachment":"inline")+"; filename=etiqueta-producto-"+producto.getId()+".pdf")
            .body(etiquetas.generar(producto)); }
        catch(IllegalArgumentException ex) { return ResponseEntity.badRequest().contentType(org.springframework.http.MediaType.TEXT_PLAIN)
            .body(ex.getMessage().getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute("formProducto") Producto producto,
                          @RequestParam(value = "archivos", required = false) MultipartFile[] archivos,
                          @RequestParam(required = false) Long contextoProveedorId,
                          HttpSession session,
                          RedirectAttributes ra) {
        conservarContexto(ra, contextoProveedorId);
        boolean esNuevo = producto.getId() == null;
        if (esNuevo && !tienePermiso(session, "crear")) {
            ra.addFlashAttribute("error", "No tienes permiso para crear productos.");
            return "redirect:/productos/listar";
        }
        if (!esNuevo && !tienePermiso(session, "editar")) {
            ra.addFlashAttribute("error", "No tienes permiso para editar productos.");
            return "redirect:/productos/listar";
        }
        try {
            productoService.validarProducto(producto);
            validarImagenes(archivos, esNuevo);
            if (!esNuevo) {
                Producto productoExistente = productoService.buscarPorId(producto.getId());
                if (productoExistente == null) {
                    ra.addFlashAttribute("error", "Producto no encontrado.");
                    return "redirect:/productos/listar";
                }
                producto.setImagenes(productoExistente.getImagenes());
                producto.setEstado(productoExistente.getEstado());
            }
            productoService.guardar(producto);
            int imagenesSubidas = guardarImagenesProducto(producto, archivos, !esNuevo);
            if (imagenesSubidas > 0) {
                productoService.guardar(producto);
            }
            ra.addFlashAttribute("success", "Producto guardado/actualizado con exito.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        } catch (IOException e) {
            ra.addFlashAttribute("error", "Error al guardar las imagenes del producto: " + e.getMessage());
        }
        return "redirect:/productos/listar";
    }

    private void conservarContexto(RedirectAttributes ra, Long proveedorId) {
        if (proveedorId != null) ra.addAttribute("proveedorId", proveedorId);
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable("id") Long id, Model model, HttpSession session, RedirectAttributes ra) {
        if (!tienePermiso(session, "editar")) {
            ra.addFlashAttribute("error", "No tienes permiso para editar productos.");
            return "redirect:/productos/listar";
        }

        Producto producto = productoService.buscarPorId(id);
        if (producto != null) {
            model.addAttribute("productos", productoService.listarTodos());
            model.addAttribute("categorias", categoriaService.listarTodas());
            model.addAttribute("proveedores", proveedorService.listar());
            model.addAttribute("historial", inventarioService.obtenerHistorialIngresos());
            agregarPermisosProducto(model, session);
            model.addAttribute("formProducto", producto);
            return "productos";
        }
        return "redirect:/productos/listar";
    }

    @PostMapping("/cambiar-estado/{id}")
    public String cambiarEstado(@PathVariable("id") Long id, HttpSession session, RedirectAttributes ra) {
        if (!tienePermiso(session, "editar")) {
            ra.addFlashAttribute("error", "No tienes permiso para cambiar el estado del producto.");
            return "redirect:/productos/listar";
        }
        Producto producto = productoService.buscarPorId(id);
        if (producto != null) {
            producto.setEstado(producto.getEstado() == 1 ? 0 : 1);
            productoService.guardar(producto);
        }
        return "redirect:/productos/listar";
    }

    @PostMapping("/ingresar-stock")
    public String ingresarStock(@RequestParam Long productoId,
                                @RequestParam Integer cantidad,
                                @RequestParam String lote,
                                @RequestParam java.time.LocalDate fechaVencimiento,
                                HttpSession session,
                                RedirectAttributes ra) {
        if (!tienePermiso(session, "editar")) {
            ra.addFlashAttribute("error", "No tienes permiso para ingresar stock.");
            return "redirect:/productos/listar";
        }
        try {
            if (cantidad == null || cantidad <= 0) {
                throw new IllegalArgumentException("La cantidad debe ser mayor a cero.");
            }
            Usuario usuario = (Usuario) session.getAttribute("usuarioLogeado");
            inventarioService.ingresarStock(productoId, cantidad, usuario, lote, fechaVencimiento);
            ra.addFlashAttribute("success", "Ingreso de stock registrado con exito.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Error al registrar el ingreso: " + e.getMessage());
        }
        return "redirect:/productos/listar";
    }

    @PostMapping("/{id}/subir-imagenes")
    public String subirImagenes(@PathVariable Long id,
                                @RequestParam("archivos") MultipartFile[] archivos,
                                HttpSession session,
                                RedirectAttributes ra) {
        if (!tienePermiso(session, "editar")) {
            ra.addFlashAttribute("error", "No tienes permiso para subir imagenes de producto.");
            return "redirect:/productos/listar";
        }
        if (noHayImagenes(archivos)) {
            ra.addFlashAttribute("error", "Por favor seleccione al menos una imagen valida.");
            return "redirect:/productos/listar";
        }

        try {
            validarImagenes(archivos, false);
            Producto producto = productoService.buscarPorId(id);
            if (producto != null) {
                int subidos = guardarImagenesProducto(producto, archivos, false);
                if (subidos > 0) {
                    productoService.guardar(producto);
                    ra.addFlashAttribute("success", "Se han subido " + subidos + " imagenes con exito.");
                }
            }
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        } catch (IOException e) {
            ra.addFlashAttribute("error", "Error al guardar archivos: " + e.getMessage());
        }
        return "redirect:/productos/listar";
    }

    private boolean noHayImagenes(MultipartFile[] archivos) {
        return archivos == null || archivos.length == 0 || (archivos.length == 1 && archivos[0].isEmpty());
    }

    private void validarImagenes(MultipartFile[] archivos, boolean requeridas) {
        if (noHayImagenes(archivos)) {
            if (requeridas) {
                throw new IllegalArgumentException("Debes cargar al menos una imagen para registrar el producto.");
            }
            return;
        }
        for (MultipartFile archivo : archivos) {
            if (archivo == null || archivo.isEmpty()) {
                continue;
            }
            String contentType = archivo.getContentType();
            if (contentType == null || !(contentType.equals("image/png") || contentType.equals("image/jpeg") || contentType.equals("image/webp"))) {
                throw new IllegalArgumentException("Solo se permiten imagenes PNG, JPG o WEBP.");
            }
            if (archivo.getSize() > MAX_IMAGEN_BYTES) {
                throw new IllegalArgumentException("Cada imagen debe pesar como maximo 5 MB.");
            }
        }
    }

    private int guardarImagenesProducto(Producto producto, MultipartFile[] archivos, boolean reemplazarImagenes) throws IOException {
        if (noHayImagenes(archivos)) {
            return 0;
        }
        if (producto.getImagenes() == null) {
            producto.setImagenes(new ArrayList<>());
        }

        String directorio = uploadDirProductos + "Producto_" + producto.getId();
        Path uploadPath = Paths.get(directorio).toAbsolutePath().normalize();
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        if (reemplazarImagenes) {
            List<ProductoImagen> anteriores = new ArrayList<>(producto.getImagenes());
            producto.getImagenes().clear();
            for (ProductoImagen imagen : anteriores) {
                eliminarArchivoImagen(imagen, uploadPath);
            }
        }

        int subidos = 0;
        for (MultipartFile archivo : archivos) {
            if (archivo.isEmpty()) continue;

            String extension = "";
            String originalFilename = archivo.getOriginalFilename();
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
            }
            String nombreUnico = UUID.randomUUID().toString() + extension;

            Path targetPath = uploadPath.resolve(nombreUnico);
            Files.write(targetPath, archivo.getBytes());

            ProductoImagen imagen = new ProductoImagen();
            imagen.setProducto(producto);
            imagen.setRutaImagen("/imagenes/productos/Producto_" + producto.getId() + "/" + nombreUnico);
            imagen.setEsPrincipal(subidos == 0 && producto.getImagenes().isEmpty());

            producto.getImagenes().add(imagen);
            subidos++;
        }
        return subidos;
    }

    private void eliminarArchivoImagen(ProductoImagen imagen, Path directorioProducto) throws IOException {
        if (imagen == null || imagen.getRutaImagen() == null || imagen.getRutaImagen().isBlank()) return;
        String nombreArchivo = Paths.get(imagen.getRutaImagen()).getFileName().toString();
        Path archivo = directorioProducto.resolve(nombreArchivo).normalize();
        if (!archivo.startsWith(directorioProducto)) {
            throw new IOException("Ruta de imagen fuera del directorio del producto");
        }
        Files.deleteIfExists(archivo);
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable("id") Long id, HttpSession session, RedirectAttributes ra) {
        if (!tienePermiso(session, "eliminar")) {
            ra.addFlashAttribute("error", "No tienes permiso para eliminar productos.");
            return "redirect:/productos/listar";
        }
        Producto producto = productoService.buscarPorId(id);
        if (producto != null) {
            producto.setEstado(2);
            productoService.guardar(producto);
            ra.addFlashAttribute("success", "Producto eliminado con exito.");
        } else {
            ra.addFlashAttribute("error", "Producto no encontrado.");
        }
        return "redirect:/productos/listar";
    }

    @GetMapping("/api/{id}")
    @ResponseBody
    public ResponseEntity<Producto> obtenerDetalleApi(@PathVariable("id") Long id, HttpSession session) {
        if (!tienePermiso(session, "ver")) {
            return ResponseEntity.status(403).build();
        }
        Producto producto = productoService.buscarPorId(id);
        if (producto != null) {
            return ResponseEntity.ok(producto);
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/api/stock-bajo")
    @ResponseBody
    public List<Producto> obtenerProductosStockBajo() {
        try {
            return productoService.listarPorStockMinimo();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    @GetMapping("/api/{id}/movimientos")
    @ResponseBody
    public ResponseEntity<?> movimientosProducto(@PathVariable Long id, HttpSession session) {
        if (!tienePermiso(session, "ver")) {
            return ResponseEntity.status(403).body("No tienes permiso para ver movimientos.");
        }
        Producto producto = productoService.buscarPorId(id);
        if (producto == null) {
            return ResponseEntity.notFound().build();
        }

        List<Map<String, Object>> movimientos = new ArrayList<>();
        List<VentaDetalle> detalles = ventaDetalleRepository.findByProductoIdOrderByVentaFechaDescVentaHoraDesc(id);
        detalles.forEach(detalle -> movimientos.add(movimientoDesdeDetalle(detalle)));

        List<Venta> ventasLegacy = ventaRepository.findByProductoIdOrderByFechaDescHoraDesc(id);
        ventasLegacy.stream()
                .filter(venta -> venta.getCantidad() != null && venta.getCantidad() > 0)
                .forEach(venta -> movimientos.add(movimientoDesdeVentaLegacy(venta)));

        double totalVendido = movimientos.stream()
                .mapToDouble(m -> m.get("subtotal") instanceof Number n ? n.doubleValue() : 0.0)
                .sum();
        int unidadesVendidas = movimientos.stream()
                .mapToInt(m -> m.get("cantidad") instanceof Number n ? n.intValue() : 0)
                .sum();

        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("producto", producto.getNombre());
        respuesta.put("stock", producto.getStock() != null ? producto.getStock() : 0);
        respuesta.put("stockMinimo", producto.getStockMinimo() != null ? producto.getStockMinimo() : 10);
        respuesta.put("movimientos", movimientos);
        respuesta.put("totalVendido", totalVendido);
        respuesta.put("unidadesVendidas", unidadesVendidas);
        return ResponseEntity.ok(respuesta);
    }

    private Map<String, Object> movimientoDesdeDetalle(VentaDetalle detalle) {
        Map<String, Object> map = new HashMap<>();
        Venta venta = detalle.getVenta();
        map.put("fecha", venta != null ? venta.getFecha() : null);
        map.put("hora", venta != null ? venta.getHora() : "");
        map.put("documento", venta != null ? venta.getNumeroDocumento() : "");
        map.put("cliente", venta != null ? venta.getNombreCliente() : "");
        map.put("precioUnitario", detalle.getPrecioUnitario());
        map.put("cantidad", detalle.getCantidad());
        map.put("subtotal", detalle.getSubtotal());
        return map;
    }

    private Map<String, Object> movimientoDesdeVentaLegacy(Venta venta) {
        Map<String, Object> map = new HashMap<>();
        int cantidad = venta.getCantidad() != null ? venta.getCantidad() : 0;
        double precio = venta.getPrecioVenta() != null ? venta.getPrecioVenta() : 0.0;
        map.put("fecha", venta.getFecha());
        map.put("hora", venta.getHora() != null ? venta.getHora() : "");
        map.put("documento", venta.getNumeroDocumento() != null ? venta.getNumeroDocumento() : "");
        map.put("cliente", venta.getNombreCliente() != null ? venta.getNombreCliente() : "");
        map.put("precioUnitario", precio);
        map.put("cantidad", cantidad);
        map.put("subtotal", venta.getTotal() != null ? venta.getTotal() : precio * cantidad);
        return map;
    }

    @GetMapping("/reporte/inventario")
    public String reporteInventario(Model model, HttpSession session) {
        if (!tienePermiso(session, "ver")) {
            return "redirect:/?error=sinPermiso";
        }

        return "redirect:/ubicaciones";
    }

    private void cargarModeloInventario(Model model) {
        model.addAttribute("productos", productoService.listarTodos());
        model.addAttribute("productosStockBajo", productoService.listarPorStockMinimo());
    }
}
