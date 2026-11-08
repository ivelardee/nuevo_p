package com.example.acceso.service;

import com.example.acceso.model.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import java.math.*;
import java.time.Instant;
import java.util.*;

@Service
public class MercadoPagoService {
 @org.springframework.beans.factory.annotation.Autowired(required=false) private ReservaService reservas;

    public static final String METODO="MERCADOPAGO";
    public static boolean esMercadoPago(String metodo) { return METODO.equalsIgnoreCase(metodo) || "MERCADOPAGO_PRUEBA".equalsIgnoreCase(metodo); }
    @PersistenceContext private EntityManager em;
    private final MercadoPagoClient client;
    private final TransactionTemplate tx;
    private final ObjectMapper json;
    private final boolean enabled;
    private final String publicKey;
    public MercadoPagoService(MercadoPagoClient client, PlatformTransactionManager manager, ObjectMapper json,
            @Value("${app.mercadopago.enabled:false}") boolean enabled,
            @Value("${app.mercadopago.public-key:${app.mercadopago.test-public-key:}}") String publicKey) {
        this.client=client;this.tx=new TransactionTemplate(manager);this.json=json;this.enabled=enabled;this.publicKey=publicKey;
    }
    public boolean habilitado() { return enabled && !publicKey.isBlank() && client.configurado(); }
    public void exigirConfiguracion() {
        if(!habilitado()) throw conflicto("Mercado Pago no está configurado.");
        client.validarConfiguracion();
    }
    private ResponseStatusException conflicto(String message) { return new ResponseStatusException(HttpStatus.CONFLICT,message); }
    public static void validarPropietario(Pedido pedido, Usuario usuario) {
        if(usuario==null || usuario.getCliente()==null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Inicia sesión con tu cuenta de cliente.");
        if(pedido==null || pedido.getCliente()==null || !Objects.equals(pedido.getCliente().getId(),usuario.getCliente().getId()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Pedido no encontrado.");
        if(!esMercadoPago(pedido.getMetodoPago())) throw new ResponseStatusException(HttpStatus.CONFLICT,"Este pedido no usa Mercado Pago.");
    }
    private Pedido pedido(Long id,Usuario usuario) {
        Pedido p=em.find(Pedido.class,id,LockModeType.PESSIMISTIC_WRITE);validarPropietario(p,usuario);return p;
    }
    private PagoMercadoPago ultimo(Long id) {
        return em.createQuery("from PagoMercadoPago p where p.pedido.id=:id order by p.creado desc",PagoMercadoPago.class)
            .setParameter("id",id).setMaxResults(1).getResultStream().findFirst().orElse(null);
    }
    private void vigente(Pedido p) {
        if(!PedidoService.ESTADO_PENDIENTE.equals(p.getEstado())) throw conflicto("El pedido ya no está disponible para pagar.");
    }
    public void validarAcceso(Long id,Usuario usuario) { tx.executeWithoutResult(s->pedido(id,usuario)); }
    public Map<String,Object> resumenPedido(Long id,Usuario usuario) {
        return tx.execute(s->{
            Pedido pedido=pedido(id,usuario);
            List<Map<String,Object>> items=new ArrayList<>();int cantidad=0;
            for(PedidoDetalle detalle:pedido.getDetalles()) {
                Producto producto=detalle.getProducto();Map<String,Object> item=new LinkedHashMap<>();
                item.put("nombre",producto==null?"Producto":producto.getNombre());
                String imagen=producto==null?null:producto.getImagenPrincipal();
                item.put("imagen",imagen==null || imagen.isBlank()?"/imagenes/productos/default.png":imagen);
                item.put("cantidad",detalle.getCantidad());item.put("precio",detalle.getPrecioUnitario());
                item.put("subtotal",detalle.getSubtotal());items.add(item);
                cantidad+=detalle.getCantidad()==null?0:detalle.getCantidad();
            }
            Map<String,Object> resumen=new LinkedHashMap<>();resumen.put("carrito",items);
            resumen.put("carritoCantidad",cantidad);resumen.put("total",pedido.getTotal());
            resumen.put("tipoEntrega",pedido.getTipoEntrega());resumen.put("direccionEntrega",pedido.getDireccionEntrega());
            return resumen;
        });
    }
    public Map<String,Object> iniciar(Long id,Usuario usuario, boolean reintentar) {
        exigirConfiguracion();
        // Verificar propiedad antes de contactar al proveedor.
        validarAcceso(id,usuario);
        return tx.execute(s->{
            Pedido pedido=pedido(id,usuario);PagoMercadoPago p=ultimo(id);
            if(p!=null && (!reintentar || !"RECHAZADO".equals(p.estado))) return vista(p);
            vigente(pedido);
            if(pedido.getTotal()==null || !Double.isFinite(pedido.getTotal()) || pedido.getTotal()<=0) throw conflicto("El pedido no tiene un importe válido.");
            p=new PagoMercadoPago();p.produccion=client.produccion();p.id=UUID.randomUUID().toString();p.pedido=pedido;
            p.importe=BigDecimal.valueOf(pedido.getTotal()).setScale(2,RoundingMode.HALF_UP);
            em.persist(p);pedido.setEstadoPago("PENDIENTE");em.flush();return vista(p);
        });
    }
    public Map<String,Object> consultar(Long id,Usuario usuario) {
        exigirConfiguracion();return tx.execute(s->{pedido(id,usuario);PagoMercadoPago p=ultimo(id);
            if(p==null)throw conflicto("Inicia el pago desde tu pedido.");return vista(p);});
    }
    public record Tarjeta(@NotBlank @Size(max=100) String token,
        @NotBlank @Pattern(regexp="[a-zA-Z0-9_]{1,40}") String metodo,
        @NotBlank @Pattern(regexp="credit_card|debit_card") String tipo,
        @NotBlank @Email @Size(max=150) String email,
        @NotBlank @Pattern(regexp="[a-zA-Z0-9_]{1,20}") String documentoTipo,
        @NotBlank @Pattern(regexp="[a-zA-Z0-9]{1,20}") String documentoNumero) {}
    public record Yape(@NotBlank @Size(max=100) String token,
        @NotBlank @Email @Size(max=150) String email,
        @NotBlank @Pattern(regexp="[0-9]{9}") String celular) {}
    public Map<String,Object> pagar(Long id,Tarjeta r,Usuario usuario) {
        return pagarOrden(id,Map.of("id",r.metodo(),"type",r.tipo(),"token",r.token(),"installments",1),
            Map.of("email",r.email(),"identification",Map.of("type",r.documentoTipo(),"number",r.documentoNumero())),usuario);
    }
    public Map<String,Object> pagarYape(Long id,Yape r,Usuario usuario) {
        return pagarOrden(id,Map.of("id","yape","type","debit_card","token",r.token()),
            Map.of("email",r.email(),"entity_type","individual","phone",Map.of("area_code","51","number",r.celular())),usuario);
    }
    private Map<String,Object> pagarOrden(Long id,Map<String,?> metodo,Map<String,?> pagador,Usuario usuario) {
        Map<String,Object> actual=consultar(id,usuario);
        if(!"CREADO".equals(actual.get("estado"))) return actualizar(id,usuario);
        String vendedor=client.verificarVendedor(); // Bloquea cuentas reales y países distintos de Perú.
        tx.executeWithoutResult(s->{
            Pedido pedido=pedido(id,usuario);PagoMercadoPago p=ultimo(id);
            if(!"CREADO".equals(p.estado))return;
            vigente(pedido);
            if(reservas!=null)reservas.asegurar(pedido,true);
            try { p.solicitud=json.writeValueAsString(Map.of("type","online","processing_mode","automatic",
                "total_amount",p.importe.toPlainString(),"external_reference",p.id,"payer",pagador,
                "transactions",Map.of("payments",List.of(Map.of("amount",p.importe.toPlainString(),"payment_method",metodo))))); }
            catch(Exception ex){throw conflicto("No se pudo preparar el pago.");}
            p.vendedorId=vendedor;p.estado="EN_PROCESO";p.actualizado=Instant.now();pedido.setEstadoPago("EN_PROCESO");em.flush();
        });
        return actualizar(id,usuario);
    }
    private record Trabajo(String id,String orden,String solicitud) {}
    public Map<String,Object> actualizar(Long id,Usuario usuario) {
        exigirConfiguracion();
        validarAcceso(id,usuario);
        actualizarPedido(id);
        return consultar(id,usuario);
    }
    // Recupera también los intentos cuando el cliente cierra la página o pierde la sesión.
    public void reconciliarPendientes() {
        if(!habilitado()) return;
        List<Long> ids=tx.execute(s->em.createQuery("select distinct p.pedido.id from PagoMercadoPago p where p.estado='EN_PROCESO' and (p.siguienteConsulta is null or p.siguienteConsulta<=:ahora)",Long.class)
            .setParameter("ahora",Instant.now()).setMaxResults(20).getResultList());
        for(Long id:ids) {
            try { actualizarPedido(id); }
            catch(RuntimeException ex) {
                org.slf4j.LoggerFactory.getLogger(MercadoPagoService.class)
                    .warn("No se pudo reconciliar el pago de prueba del pedido {}; se volverá a consultar.",id);
            }
        }
    }
    private void actualizarPedido(Long id) {
        Trabajo trabajo=tx.execute(s->{
            em.find(Pedido.class,id,LockModeType.PESSIMISTIC_WRITE);PagoMercadoPago p=ultimo(id);
            if(p==null)throw conflicto("Inicia el pago desde tu pedido.");
            if(!"EN_PROCESO".equals(p.estado) || p.siguienteConsulta!=null && p.siguienteConsulta.isAfter(Instant.now()))return null;
            if(p.ordenId==null && !PedidoService.ESTADO_PENDIENTE.equals(p.pedido.getEstado())) {
                p.estado="REVISION";p.detalle="PEDIDO_NO_DISPONIBLE";p.solicitud=null;
                p.pedido.setEstadoPago("REVISION");return null;
            }
            p.siguienteConsulta=Instant.now().plusSeconds(30);return new Trabajo(p.id,p.ordenId,p.solicitud);
        });
        if(trabajo!=null) {
            try {
                JsonNode respuesta=trabajo.orden()==null ? client.crear(trabajo.id(),trabajo.solicitud()) : client.consultar(trabajo.orden());
                tx.executeWithoutResult(s->{em.find(Pedido.class,id,LockModeType.PESSIMISTIC_WRITE);PagoMercadoPago p=em.find(PagoMercadoPago.class,trabajo.id());aplicar(p,respuesta);if(reservas!=null && "RECHAZADO".equals(p.estado))reservas.liberar(p.pedido);});
            } catch(MercadoPagoClient.Fallo ex) {
                tx.executeWithoutResult(s->{em.find(Pedido.class,id,LockModeType.PESSIMISTIC_WRITE);PagoMercadoPago p=em.find(PagoMercadoPago.class,trabajo.id());
                    if(!"EN_PROCESO".equals(p.estado))return;
                    if(ex.definitivo && trabajo.orden()==null) {p.estado="RECHAZADO";p.solicitud=null;p.pedido.setEstadoPago("RECHAZADO");p.detalle="SOLICITUD_INVALIDA";}
                    else p.detalle="VERIFICANDO_RESPUESTA";
                    if(reservas!=null && "RECHAZADO".equals(p.estado))reservas.liberar(p.pedido);
                    p.actualizado=Instant.now();
                });
                if(ex.definitivo && trabajo.orden()==null)throw ex;
            }
        }
    }
    static boolean importeIgual(BigDecimal importe,JsonNode value) {
        try{return importe.compareTo(new BigDecimal(value.asText()))==0;}catch(Exception ex){return false;}
    }
    static void aplicar(PagoMercadoPago p,JsonNode r) {
        if(!"EN_PROCESO".equals(p.estado))return;
        String orden=r.path("id").asText();
        boolean valido=orden.matches("[A-Za-z0-9_-]{1,80}") && p.id.equals(r.path("external_reference").asText())
            && Objects.equals(p.vendedorId,r.path("user_id").asText()) && "PER".equals(r.path("country_code").asText())
            && (r.path("currency").isMissingNode() || "PEN".equals(r.path("currency").asText()))
            && r.path("live_mode").asBoolean(false)==p.produccion && (p.ordenId==null || p.ordenId.equals(orden)) && importeIgual(p.importe,r.path("total_amount"));
        p.actualizado=Instant.now();
        if(!valido){p.estado="REVISION";p.detalle="RESPUESTA_NO_COINCIDE";p.solicitud=null;p.pedido.setEstadoPago("REVISION");return;}
        p.ordenId=orden;p.solicitud=null;
        String estado=r.path("status").asText(),detalle=r.path("status_detail").asText();p.detalle=detalle.substring(0,Math.min(80,detalle.length()));
        if("processed".equals(estado) && "accredited".equals(detalle)) {
            if(!importeIgual(p.importe,r.path("total_paid_amount")) || !PedidoService.ESTADO_PENDIENTE.equals(p.pedido.getEstado())) {
                p.estado="REVISION";p.detalle="VERIFICAR_IMPORTE_O_PEDIDO";p.pedido.setEstadoPago("REVISION");return;
            }
            p.estado="APROBADO";p.pedido.setEstadoPago("VERIFICADO");p.pedido.setFechaVerificacionPago(java.time.LocalDate.now());p.pedido.setCodigoOperacion("MP-"+p.id);
        } else if(Set.of("failed","canceled","expired").contains(estado)) {p.estado="RECHAZADO";p.pedido.setEstadoPago("RECHAZADO");}
        else if(Set.of("refunded","charged_back").contains(estado)){p.estado="REVISION";p.pedido.setEstadoPago("REVISION");}
    }
    private Map<String,Object> vista(PagoMercadoPago p) {
        Map<String,Object> v=new LinkedHashMap<>();v.put("id",p.id);v.put("pedidoId",p.pedido.getId());v.put("importe",p.importe);
        v.put("estado",p.estado);v.put("detalle",p.detalle);v.put("ordenId",p.ordenId);v.put("publicKey",publicKey);v.put("modo",METODO);
        v.put("cancelado",PedidoService.ESTADO_CANCELADO.equals(p.pedido.getEstado()));return v;
    }
}
