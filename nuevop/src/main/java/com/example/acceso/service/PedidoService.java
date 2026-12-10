package com.example.acceso.service;

import com.example.acceso.model.Cliente;
import com.example.acceso.model.Pedido;
import com.example.acceso.model.PedidoDetalle;
import com.example.acceso.model.Producto;
import com.example.acceso.model.SerieComprobante;
import com.example.acceso.model.Usuario;
import com.example.acceso.model.Venta;
import com.example.acceso.model.VentaDetalle;
import com.example.acceso.repository.PedidoDetalleRepository;
import com.example.acceso.repository.PedidoRepository;
import com.example.acceso.repository.ProductoRepository;
import com.example.acceso.repository.SerieComprobanteRepository;
import com.example.acceso.repository.VentaDetalleRepository;
import com.example.acceso.repository.VentaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class PedidoService {
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.example.acceso.service.AuditoriaService auditoria;
 @org.springframework.beans.factory.annotation.Autowired(required=false) private ReservaService reservas;

 @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager entityManager;

 @org.springframework.beans.factory.annotation.Autowired(required=false) private LoteService lotes;

    public static final String ESTADO_PENDIENTE = "PENDIENTE";
    public static final String ESTADO_LISTO = "LISTO";
    public static final String ESTADO_ATENDIDO = "ATENDIDO";
    public static final String ESTADO_ENTREGADO = "ENTREGADO";
    public static final String ESTADO_CANCELADO = "CANCELADO";

    private final PedidoRepository pedidoRepository;
    private final PedidoDetalleRepository pedidoDetalleRepository;
    private final ProductoRepository productoRepository;
    private final VentaRepository ventaRepository;
    private final VentaDetalleRepository ventaDetalleRepository;
    private final SerieComprobanteRepository serieComprobanteRepository;
    private final PromocionService promocionService;
    private final CorreoService correoService;
    private final InventarioService inventarioService;

    public PedidoService(PedidoRepository pedidoRepository,
                         PedidoDetalleRepository pedidoDetalleRepository,
                         ProductoRepository productoRepository,
                         VentaRepository ventaRepository,
                         VentaDetalleRepository ventaDetalleRepository,
                         SerieComprobanteRepository serieComprobanteRepository,
                         PromocionService promocionService,
                         CorreoService correoService, InventarioService inventarioService) {
        this.pedidoRepository = pedidoRepository;
        this.pedidoDetalleRepository = pedidoDetalleRepository;
        this.productoRepository = productoRepository;
        this.ventaRepository = ventaRepository;
        this.ventaDetalleRepository = ventaDetalleRepository;
        this.serieComprobanteRepository = serieComprobanteRepository;
        this.promocionService = promocionService;
        this.correoService = correoService;
        this.inventarioService = inventarioService;
    }

    @Transactional
    public Pedido crearPedido(Usuario usuario, Map<Long, Integer> carrito, String tipoEntrega, String metodoPago,
                              String direccionEntrega, String nota, String codigoOperacion, String capturaPago) {
        if (usuario == null || usuario.getCliente() == null) {
            throw new IllegalArgumentException("Solo clientes registrados pueden crear pedidos.");
        }
        if (carrito == null || carrito.isEmpty()) {
            throw new IllegalArgumentException("El carrito esta vacio.");
        }

        String entrega = normalizarEntrega(tipoEntrega);
        String pago = normalizarMetodoPago(metodoPago);
        String direccion = direccionEntrega == null ? "" : direccionEntrega.trim();
        if ("DELIVERY".equals(entrega) && direccion.isBlank()) {
            throw new IllegalArgumentException("Ingresa una direccion para delivery.");
        }

        Pedido pedido = new Pedido();
        pedido.setCliente(usuario.getCliente());
        pedido.setUsuario(usuario);
        pedido.setTipoEntrega(entrega);
        pedido.setMetodoPago(pago);
        pedido.setDireccionEntrega("DELIVERY".equals(entrega) ? direccion : null);
        pedido.setNota(nota == null || nota.isBlank() ? null : nota.trim());
        pedido.setCodigoOperacion(codigoOperacion == null || codigoOperacion.isBlank() ? null : codigoOperacion.trim());
        pedido.setCapturaPago(capturaPago == null || capturaPago.isBlank() ? null : capturaPago.trim());
        pedido.setEstadoPago("PENDIENTE");
        pedido.setEstado(ESTADO_PENDIENTE);

        double total = 0.0;
        double subtotal = 0.0;
        for (Map.Entry<Long, Integer> item : new java.util.TreeMap<>(carrito).entrySet()) {
            Producto producto = productoRepository.findByIdForUpdate(item.getKey())
                    .orElseThrow(() -> new IllegalArgumentException("Un producto del carrito ya no existe."));
            if(entityManager!=null)entityManager.refresh(producto,jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
            int cantidad = item.getValue() == null ? 0 : item.getValue();
            if (cantidad <= 0) continue;
            if (producto.getEstado() == null || producto.getEstado() != 1) {
                throw new IllegalArgumentException("El producto " + producto.getNombre() + " no esta disponible.");
            }
            if (producto.getStock() == null || producto.getStock() < cantidad) {
                throw new IllegalArgumentException("No hay stock suficiente para " + producto.getNombre() + ".");
            }

            double precio = promocionService.precioPromocional(producto);
            PedidoDetalle detalle = new PedidoDetalle();
            detalle.setPedido(pedido);
            detalle.setProducto(producto);
            detalle.setCantidad(cantidad);
            detalle.setPrecioUnitario(precio);
            detalle.setSubtotal(com.example.acceso.util.PrecioCantidad.total(producto,cantidad,precio));
            subtotal += precio * cantidad;
            pedido.getDetalles().add(detalle);
            total += detalle.getSubtotal();
        }
        if (pedido.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("El carrito esta vacio.");
        }
        pedido.setSubtotal(subtotal);
        pedido.setTotal(total);
        pedido=pedidoRepository.save(pedido);
        if(reservas!=null)reservas.asegurar(pedido,false);
        if(auditoria!=null) auditoria.registrar(auditoria.actual(),"Pedido creado","pedido/"+pedido.getId(),null,"Total="+pedido.getTotal()+" estado="+pedido.getEstado());
        return pedido;
    }

    @Transactional
    public void cambiarEstadoPago(Long pedidoId, String estadoPago) {
        Pedido pedido = pedidoRepository.bloquear(pedidoId).orElse(null);
        if (pedido == null) {
            throw new IllegalArgumentException("Pedido no encontrado.");
        }
        exigirPagoAprobado(pedido);
        String normalizado = estadoPago == null ? "" : estadoPago.trim().toUpperCase(Locale.ROOT);
        if (!List.of("PENDIENTE", "VERIFICADO", "OBSERVADO").contains(normalizado)) {
            throw new IllegalArgumentException("Estado de pago invalido.");
        }
        if(reservas!=null && "VERIFICADO".equals(normalizado))reservas.asegurar(pedido,true);
        String estadoPagoAnterior = pedido.getEstadoPago();
        pedido.setEstadoPago(normalizado);
        pedido.setFechaVerificacionPago("VERIFICADO".equals(normalizado) ? LocalDate.now() : null);
        pedidoRepository.save(pedido);
        if(auditoria!=null) auditoria.registrar(auditoria.actual(),"Pago de pedido revisado","pedido/"+pedidoId,estadoPagoAnterior,normalizado);
    }

    public List<Pedido> listarTodos() {
        return pedidoRepository.findAllByOrderByFechaDescHoraDesc();
    }

    public List<Pedido> listarPorCliente(Cliente cliente) {
        if (cliente == null) return List.of();
        return pedidoRepository.findByClienteOrderByFechaDescHoraDesc(cliente);
    }

    public List<PedidoDetalle> obtenerDetalles(Pedido pedido) {
        return pedidoDetalleRepository.findByPedido(pedido);
    }

    public Pedido buscarPorId(Long id) {
        return pedidoRepository.findById(id).orElse(null);
    }

    @Transactional
    public void cambiarEstado(Long pedidoId, String estado) {
        Pedido pedido = pedidoRepository.bloquear(pedidoId).orElse(null);
        if (pedido == null) {
            throw new IllegalArgumentException("Pedido no encontrado.");
        }
        String normalizado = estado == null ? "" : estado.trim().toUpperCase(Locale.ROOT);
        if (!List.of(ESTADO_PENDIENTE, ESTADO_LISTO, ESTADO_ATENDIDO, ESTADO_ENTREGADO, ESTADO_CANCELADO).contains(normalizado)) {
            throw new IllegalArgumentException("Estado de pedido invalido.");
        }
        if(ESTADO_CANCELADO.equals(normalizado))validarCancelacionPago(pedido);
        if (!ESTADO_CANCELADO.equals(normalizado) && !ESTADO_PENDIENTE.equals(normalizado)) exigirPagoAprobado(pedido);
        if (ESTADO_ENTREGADO.equals(pedido.getEstado()) && (ESTADO_ENTREGADO.equals(normalizado) || ESTADO_ATENDIDO.equals(normalizado))) return;
        validarCambioEstado(pedido.getEstado(), ESTADO_ATENDIDO.equals(normalizado) ? ESTADO_ENTREGADO : normalizado);
        if (ESTADO_ENTREGADO.equals(normalizado) || ESTADO_ATENDIDO.equals(normalizado)) {
            generarBoletaSiCorresponde(pedido);
            normalizado = ESTADO_ENTREGADO;
        }
        if(reservas!=null && ESTADO_CANCELADO.equals(normalizado))reservas.liberar(pedido);
        String estadoAnterior = pedido.getEstado();
        pedido.setEstado(normalizado);
        pedidoRepository.save(pedido);
        if(auditoria!=null) auditoria.registrar(auditoria.actual(),ESTADO_CANCELADO.equals(normalizado) ? "Pedido cancelado" : "Estado de pedido modificado","pedido/"+pedidoId,estadoAnterior,normalizado);
    }

    @Transactional
    public void cancelarPorCliente(Long pedidoId, Usuario usuario) {
        Pedido pedido = pedidoRepository.bloquear(pedidoId).orElse(null);
        if (pedido == null || usuario == null || usuario.getCliente() == null
                || pedido.getCliente() == null || !pedido.getCliente().getId().equals(usuario.getCliente().getId())) {
            throw new IllegalArgumentException("Pedido no encontrado.");
        }
        if (!List.of(ESTADO_PENDIENTE, ESTADO_LISTO).contains(pedido.getEstado())) {
            throw new IllegalArgumentException("Solo puedes cancelar pedidos pendientes o listos.");
        }
        validarCancelacionPago(pedido);
        if(reservas!=null)reservas.liberar(pedido);
        String estadoAnterior = pedido.getEstado();
        pedido.setEstado(ESTADO_CANCELADO);
        pedidoRepository.save(pedido);
        if(auditoria!=null) auditoria.registrar(usuario,"Pedido cancelado por cliente","pedido/"+pedidoId,estadoAnterior,ESTADO_CANCELADO);
    }

    @Transactional
    public void notificarListoPorCorreo(Long pedidoId) throws Exception {
        Pedido pedido = pedidoRepository.bloquear(pedidoId).orElse(null);
        if (pedido == null) throw new IllegalArgumentException("Pedido no encontrado.");
        exigirPagoAprobado(pedido);
        if (pedido.getCliente() == null || pedido.getCliente().getCorreo() == null || pedido.getCliente().getCorreo().isBlank()) {
            throw new IllegalArgumentException("El cliente no tiene correo registrado.");
        }
        correoService.enviarTexto(pedido.getCliente().getCorreo(), "Tu pedido esta listo - Natural Time", mensajePedidoListo(pedido));
        pedido.setNotificadoListo(true);
        if (ESTADO_PENDIENTE.equals(pedido.getEstado())) pedido.setEstado(ESTADO_LISTO);
        pedidoRepository.save(pedido);
    }

    @Transactional
    public String crearWhatsappListoUrl(Long pedidoId) {
        Pedido pedido = pedidoRepository.bloquear(pedidoId).orElse(null);
        if (pedido == null) throw new IllegalArgumentException("Pedido no encontrado.");
        exigirPagoAprobado(pedido);
        if (pedido.getCliente() == null || pedido.getCliente().getCelular() == null || pedido.getCliente().getCelular().isBlank()) {
            throw new IllegalArgumentException("El cliente no tiene celular registrado.");
        }
        String numero = pedido.getCliente().getCelular().replaceAll("\\D", "");
        if (!numero.startsWith("51")) numero = "51" + numero;
        pedido.setNotificadoListo(true);
        if (ESTADO_PENDIENTE.equals(pedido.getEstado())) pedido.setEstado(ESTADO_LISTO);
        pedidoRepository.save(pedido);
        return "https://wa.me/" + numero + "?text=" + URLEncoder.encode(mensajePedidoListo(pedido), StandardCharsets.UTF_8);
    }

    public long contarPendientes() {
        return pedidoRepository.countByEstado(ESTADO_PENDIENTE);
    }

    private void validarCancelacionPago(Pedido pedido) {
        if(MercadoPagoService.esMercadoPago(pedido.getMetodoPago()) && !java.util.Set.of("PENDIENTE","RECHAZADO","REEMBOLSADO").contains(java.util.Objects.toString(pedido.getEstadoPago(),"")))
            throw new IllegalArgumentException("Este pedido tiene un pago aprobado o en proceso. Resuelve el pago o reembolso antes de cancelar");
    }

    private void validarCambioEstado(String estadoActual, String nuevoEstado) {
        String actual = estadoActual == null ? ESTADO_PENDIENTE : estadoActual.trim().toUpperCase(Locale.ROOT);
        if (actual.equals(nuevoEstado)) {
            return;
        }
        if (ESTADO_ENTREGADO.equals(actual)) {
            throw new IllegalArgumentException("Un pedido entregado ya no puede cambiar de estado.");
        }
        if (ESTADO_CANCELADO.equals(actual)) {
            throw new IllegalArgumentException("Un pedido cancelado ya no puede cambiar de estado.");
        }
        if (ESTADO_LISTO.equals(actual) && ESTADO_PENDIENTE.equals(nuevoEstado)) {
            throw new IllegalArgumentException("Un pedido listo no puede regresar a pendiente.");
        }
        if (ESTADO_CANCELADO.equals(nuevoEstado) && !List.of(ESTADO_PENDIENTE, ESTADO_LISTO).contains(actual)) {
            throw new IllegalArgumentException("Solo se puede cancelar un pedido pendiente o listo.");
        }
    }

    private void generarBoletaSiCorresponde(Pedido pedido) {
        if (pedido.getVenta() != null) return;
        if(reservas!=null)reservas.asegurar(pedido,true);
        SerieComprobante serie = serieComprobanteRepository.findByNombreIgnoreCase("Nota de Venta")
                .or(() -> serieComprobanteRepository.findByCodigoIgnoreCase("NV"))
                .orElseThrow(() -> new IllegalStateException("No existe una serie de Nota de Venta activa."));
        serie = serieComprobanteRepository.findByIdForUpdate(serie.getId())
                .orElseThrow(() -> new IllegalStateException("No existe una serie de Nota de Venta activa."));
        if (!Boolean.TRUE.equals(serie.getActivo())) {
            throw new IllegalStateException("La serie de Nota de Venta no esta activa.");
        }

        Venta venta = new Venta();
        venta.setUsuario(pedido.getUsuario());
        venta.setSerieComprobante(serie);
        venta.setNumeroDocumento(generarNumeroDocumento(serie));
        venta.setDocumentoCliente(pedido.getCliente().getDocumento());
        venta.setNombreCliente(pedido.getCliente().getNombre());
        venta.setTipoComprobante("NOTA DE VENTA");
        venta.setFormaPago("CONTADO");
        venta.setMetodoPago(MercadoPagoService.esMercadoPago(pedido.getMetodoPago()) ? MercadoPagoService.METODO : pedido.getMetodoPago());
        venta.setSubtotal(pedido.getSubtotal());
        venta.setDescuento(Math.max(0.0,pedido.getSubtotal()-pedido.getTotal()));
        venta.setTotal(pedido.getTotal());
        venta.setDeuda(0.0);
        venta.setFecha(LocalDate.now());
        venta.setHora(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        venta.setEstado("COMPLETADA");
        venta.setNota("Generada automaticamente desde pedido #" + pedido.getId());
        venta = ventaRepository.save(venta);

        for (PedidoDetalle pedidoDetalle : obtenerDetalles(pedido)) {
            Producto producto = pedidoDetalle.getProducto() == null ? null
                    : productoRepository.findByIdForUpdate(pedidoDetalle.getProducto().getId()).orElse(null);
            if(producto!=null && entityManager!=null)entityManager.refresh(producto,jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
            int cantidad = pedidoDetalle.getCantidad() != null ? pedidoDetalle.getCantidad() : 0;
            if (producto == null || cantidad <= 0) continue;
            int stock = producto.getStock() != null ? producto.getStock() : 0;
            if (stock < cantidad) {
                throw new IllegalStateException("Stock insuficiente para generar boleta de " + producto.getNombre() + ".");
            }
            if(lotes!=null) lotes.salida(producto,null,cantidad,venta,"VENTA");
            producto.setStock(stock - cantidad);
            productoRepository.save(producto);
            inventarioService.sincronizarGeneral(producto);

            VentaDetalle ventaDetalle = new VentaDetalle();
            ventaDetalle.setVenta(venta);
            ventaDetalle.setProducto(producto);
            ventaDetalle.setCantidad(cantidad);
            ventaDetalle.setPrecioUnitario(pedidoDetalle.getPrecioUnitario());
            ventaDetalle.setSubtotal(pedidoDetalle.getPrecioUnitario()*cantidad);
            ventaDetalleRepository.save(ventaDetalle);
        }
        pedido.setVenta(venta);
        if(reservas!=null)reservas.liberar(pedido);
    }

    private String generarNumeroDocumento(SerieComprobante serie) {
        int nuevoCorrelativo = (serie.getCorrelativoActual() != null ? serie.getCorrelativoActual() : 0) + 1;
        serie.setCorrelativoActual(nuevoCorrelativo);
        serieComprobanteRepository.save(serie);
        return String.format("%s-%08d", serie.getCodigo(), nuevoCorrelativo);
    }

    private String mensajePedidoListo(Pedido pedido) {
        String entrega = "DELIVERY".equals(pedido.getTipoEntrega())
                ? "Tu pedido ya esta listo y sera enviado por delivery."
                : "Tu pedido ya esta listo para recojo en tienda.";
        return "Hola " + pedido.getCliente().getNombre() + ",\n\n"
                + entrega + "\n\n"
                + "Pedido: #" + pedido.getId() + "\n"
                + "Total: S/ " + String.format(Locale.US, "%.2f", pedido.getTotal() != null ? pedido.getTotal() : 0) + "\n"
                + "Estado: " + pedido.getEstado() + "\n\n"
                + "Gracias por comprar en Natural Time.";
    }

    private String normalizarEntrega(String tipoEntrega) {
        String valor = tipoEntrega == null ? "" : tipoEntrega.trim().toUpperCase(Locale.ROOT);
        if ("RECOJO".equals(valor) || "DELIVERY".equals(valor)) {
            return valor;
        }
        throw new IllegalArgumentException("Selecciona recojo en tienda o delivery.");
    }

    private void exigirPagoAprobado(Pedido pedido) {
        if (MercadoPagoService.esMercadoPago(pedido.getMetodoPago())
                && !List.of("VERIFICADO", "PRUEBA_APROBADA").contains(java.util.Objects.toString(pedido.getEstadoPago(), "")))
            throw new IllegalArgumentException("Espera la aprobación del pago de Mercado Pago antes de preparar o entregar el pedido.");
    }

    private String normalizarMetodoPago(String metodoPago) {
        String valor = metodoPago == null ? "" : metodoPago.trim().toUpperCase(Locale.ROOT);
        if (MercadoPagoService.esMercadoPago(valor)) return MercadoPagoService.METODO;
        if (List.of(MercadoPagoService.METODO, "YAPE", "PLIN", "PAGO_QR", "TRANSFERENCIA", "TARJETA_DEBITO", "TARJETA_CREDITO").contains(valor)) {
            return valor;
        }
        throw new IllegalArgumentException("Selecciona un medio de pago online valido.");
    }
}
