package com.example.acceso.service;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(showSql = false, properties = {"spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false"})
@Import({PedidoService.class, InventarioService.class, AuditoriaService.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class PedidoEntregaConcurrencyTest {
    @Autowired PedidoService servicio;
    @Autowired EntityManager em;
    @Autowired PlatformTransactionManager transactionManager;
    @Autowired VentaRepository ventas;
    @Autowired ProductoRepository productos;
    @Autowired InventarioUbicacionRepository inventarios;
    @MockitoBean PromocionService promociones;
    @MockitoBean CorreoService correo;

    @Test void entregasSimultaneasGeneranUnaVentaYUnDescuentoDeStock() throws Exception {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        Long[] ids = tx.execute(status -> {
            Cliente cliente = new Cliente(); cliente.setNombre("Cliente de prueba"); cliente.setDocumento("12345678"); em.persist(cliente);
            Producto producto = new Producto(); producto.setCategoria(null); producto.setProveedor(null);
            producto.setNombre("Producto de prueba"); producto.setPrecio(10.0); producto.setStock(10); em.persist(producto);
            UbicacionInventario general = new UbicacionInventario(); general.setCodigo("ALG-001");
            general.setNombre("General"); general.setTipo(UbicacionInventario.Tipo.ALMACEN_GENERAL); em.persist(general);
            InventarioUbicacion inv = new InventarioUbicacion(); inv.setProducto(producto); inv.setUbicacion(general); inv.setStock(10); em.persist(inv);
            SerieComprobante serie = new SerieComprobante(); serie.setNombre("Nota de Venta"); serie.setCodigo("NV");
            serie.setActivo(true); serie.setCorrelativoActual(0); em.persist(serie);
            Pedido pedido = new Pedido(); pedido.setCliente(cliente); pedido.setTipoEntrega("RECOJO");
            pedido.setMetodoPago("MERCADOPAGO"); pedido.setEstadoPago("VERIFICADO"); pedido.setSubtotal(20.0); pedido.setTotal(20.0);
            PedidoDetalle detalle = new PedidoDetalle(); detalle.setPedido(pedido); detalle.setProducto(producto);
            detalle.setCantidad(2); detalle.setPrecioUnitario(10.0); detalle.setSubtotal(20.0);
            pedido.getDetalles().add(detalle); em.persist(pedido); em.flush();
            return new Long[]{pedido.getId(), producto.getId(), general.getId()};
        });
        CountDownLatch primeraEntregada = new CountDownLatch(1);
        CountDownLatch permitirCommit = new CountDownLatch(1);
        CountDownLatch segundaIniciada = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<?> primera = pool.submit(() -> tx.executeWithoutResult(status -> {
                servicio.cambiarEstado(ids[0], "ENTREGADO");
                primeraEntregada.countDown();
                esperar(permitirCommit);
            }));
            try {
                assertTrue(primeraEntregada.await(10, TimeUnit.SECONDS));
                Future<?> segunda = pool.submit(() -> {
                    segundaIniciada.countDown(); servicio.cambiarEstado(ids[0], "ENTREGADO");
                });
                assertTrue(segundaIniciada.await(5, TimeUnit.SECONDS));
                // La segunda entrega debe esperar a que termine la primera transaccion.
                assertThrows(TimeoutException.class, () -> segunda.get(250, TimeUnit.MILLISECONDS));
                permitirCommit.countDown();
                primera.get(10, TimeUnit.SECONDS); segunda.get(10, TimeUnit.SECONDS);
            } finally { permitirCommit.countDown(); }
        }
        tx.executeWithoutResult(status -> {
            assertEquals(1, ventas.count());
            assertEquals(8, productos.findById(ids[1]).orElseThrow().getStock());
            assertEquals(8, inventarios.findByProductoIdAndUbicacionId(ids[1], ids[2]).orElseThrow().getStock());
        });
    }
    private static void esperar(CountDownLatch latch) {
        try { if (!latch.await(10, TimeUnit.SECONDS)) throw new AssertionError("Tiempo de espera agotado"); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new AssertionError(e); }
    }
}
