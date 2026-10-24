package com.example.acceso.config;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import com.example.acceso.service.UbicacionInventarioService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class InventarioUbicacionInitializer implements ApplicationRunner {
    private final UbicacionInventarioRepository ubicaciones;
    private final InventarioUbicacionRepository inventarios;
    private final ProductoRepository productos;
    private final MovimientoUbicacionRepository movimientos;
    public InventarioUbicacionInitializer(UbicacionInventarioRepository u, InventarioUbicacionRepository i,
            ProductoRepository p, MovimientoUbicacionRepository m) { ubicaciones=u; inventarios=i; productos=p; movimientos=m; }
    @Override @Transactional
    public void run(ApplicationArguments args) {
        UbicacionInventario general = ubicaciones.findByCodigo(UbicacionInventarioService.CODIGO_ALMACEN_GENERAL).orElseGet(() -> {
            UbicacionInventario u = new UbicacionInventario(); u.setCodigo(UbicacionInventarioService.CODIGO_ALMACEN_GENERAL);
            u.setNombre("Almacén General"); u.setTipo(UbicacionInventario.Tipo.ALMACEN_GENERAL); return ubicaciones.save(u);
        });
        UbicacionInventario almacenMusas = ubicaciones.findByCodigo("ALM-MUSAS").orElseGet(() -> {
            UbicacionInventario u = new UbicacionInventario();
            u.setCodigo("ALM-MUSAS");
            u.setNombre("MUSAS");
            u.setTipo(UbicacionInventario.Tipo.ALMACEN);
            u.setActivo(true);
            return ubicaciones.save(u);
        });
        String[][] sucursales = {{"STAND-03","Stand 03"},{"STAND-33","Stand 33"},{"STAND-37","Stand 37"},{"MUSAS","Musas"},{"BALTA","Balta"},{"PEDRO-RUIZ","Pedro Ruiz"}};
        for (String[] s : sucursales) {
            if (ubicaciones.findByCodigo(s[0]).isEmpty()
                    && ubicaciones.findAll().stream().noneMatch(u ->
                        com.example.acceso.util.IdentidadUbicacion.mismoNombre(u.getNombre(), s[1]))) {
                UbicacionInventario t = new UbicacionInventario(); t.setCodigo(s[0]); t.setNombre(s[1]); t.setTipo(UbicacionInventario.Tipo.SUCURSAL); ubicaciones.save(t);
            }
        }
        for (Producto producto : productos.findAll()) {
            if (!inventarios.existsByProductoIdAndUbicacionId(producto.getId(), general.getId())) {
                InventarioUbicacion inv = new InventarioUbicacion(); inv.setProducto(producto); inv.setUbicacion(general);
                inv.setStock(producto.getStock() != null ? producto.getStock() : 0);
                inv.setStockMinimo(producto.getStockMinimo() != null ? producto.getStockMinimo() : 10); inventarios.save(inv);
            }
            if (!inventarios.existsByProductoIdAndUbicacionId(producto.getId(), almacenMusas.getId())) {
                InventarioUbicacion inv = new InventarioUbicacion(); inv.setProducto(producto); inv.setUbicacion(almacenMusas);
                inv.setStock(0); inv.setStockMinimo(producto.getStockMinimo() != null ? producto.getStockMinimo() : 10);
                inventarios.save(inv);
            }
            if (!movimientos.existsByUbicacionIdAndProductoId(general.getId(), producto.getId())) {
                int stock = producto.getStock() != null ? producto.getStock() : 0;
                MovimientoUbicacion movimiento = new MovimientoUbicacion(); movimiento.setUbicacion(general);
                movimiento.setProducto(producto); movimiento.setTipo("ENTRADA"); movimiento.setMotivo("SALDO_INICIAL");
                movimiento.setCantidad(stock); movimiento.setStockAnterior(0); movimiento.setStockPosterior(stock);
                movimiento.setReferencia("MIGRACION"); movimiento.setObservacion("Saldo migrado desde el inventario general anterior.");
                movimientos.save(movimiento);
            }
        }
    }
}
