package com.example.acceso.service;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class UbicacionInventarioService {
    @org.springframework.beans.factory.annotation.Autowired private AuditoriaService auditoria;
 @org.springframework.beans.factory.annotation.Autowired(required=false) private ReservaService reservas;

 @org.springframework.beans.factory.annotation.Autowired(required=false) private LoteService lotes;

    public static final String CODIGO_ALMACEN_GENERAL = "ALG-001";
    private final UbicacionInventarioRepository ubicacionRepository;
    private final InventarioUbicacionRepository inventarioRepository;
    private final TransferenciaInventarioRepository transferenciaRepository;
    private final ProductoRepository productoRepository;
    private final MovimientoUbicacionRepository movimientoRepository;

    public UbicacionInventarioService(UbicacionInventarioRepository ubicacionRepository,
            InventarioUbicacionRepository inventarioRepository,
            TransferenciaInventarioRepository transferenciaRepository, ProductoRepository productoRepository,
            MovimientoUbicacionRepository movimientoRepository) {
        this.ubicacionRepository = ubicacionRepository;
        this.inventarioRepository = inventarioRepository;
        this.transferenciaRepository = transferenciaRepository;
        this.productoRepository = productoRepository;
        this.movimientoRepository = movimientoRepository;
    }

    public List<UbicacionInventario> listar() {
        return ubicacionRepository.findAllByOrderByTipoAscNombreAsc().stream()
                .collect(java.util.stream.Collectors.toMap(
                        u -> u.getTipo().name() + ":" + com.example.acceso.util.IdentidadUbicacion.nombre(u.getNombre()),
                        u -> u,
                        (primera, repetida) -> datosMasCompletos(primera, repetida),
                        java.util.LinkedHashMap::new))
                .values().stream().toList();
    }

    private UbicacionInventario datosMasCompletos(UbicacionInventario primera, UbicacionInventario repetida) {
        int datosPrimera = (primera.getDireccion() == null || primera.getDireccion().isBlank() ? 0 : 1)
                + (primera.getTelefono() == null || primera.getTelefono().isBlank() ? 0 : 1);
        int datosRepetida = (repetida.getDireccion() == null || repetida.getDireccion().isBlank() ? 0 : 1)
                + (repetida.getTelefono() == null || repetida.getTelefono().isBlank() ? 0 : 1);
        return datosRepetida > datosPrimera ? repetida : primera;
    }
    public List<InventarioUbicacion> inventario(Long ubicacionId) { return inventarioRepository.findByUbicacionIdOrderByProductoNombreAsc(ubicacionId); }
    public List<TransferenciaInventario> transferencias() { return transferenciaRepository.findAllByOrderByFechaDesc(); }
    public List<MovimientoUbicacion> movimientos(Long ubicacionId) { return movimientoRepository.findByUbicacionIdOrderByFechaDesc(ubicacionId); }
    public UbicacionInventario buscar(Long id) { return id == null ? null : ubicacionRepository.findById(id).orElse(null); }
    public UbicacionInventario almacenGeneral() { return ubicacionRepository.findByCodigo(CODIGO_ALMACEN_GENERAL).orElseThrow(); }

    @Transactional
    public UbicacionInventario asegurarAlmacenMusas() {
        return ubicacionRepository.findByCodigo("ALM-MUSAS").orElseGet(() -> {
            UbicacionInventario u = new UbicacionInventario();
            u.setCodigo("ALM-MUSAS");
            u.setNombre("MUSAS");
            u.setTipo(UbicacionInventario.Tipo.ALMACEN);
            u.setActivo(true);
            return ubicacionRepository.save(u);
        });
    }

    @Transactional
    public UbicacionInventario guardar(UbicacionInventario ubicacion) {
        boolean nueva=ubicacion.getId()==null;
        String antes=auditoria==null?null:auditoria.anterior("ubicacion",ubicacion.getId());
        if (ubicacion.getNombre() == null || ubicacion.getNombre().trim().length() < 3) throw new IllegalArgumentException("Ingrese un nombre válido.");
        if (ubicacion.getCodigo() == null || !ubicacion.getCodigo().trim().toUpperCase().matches("[A-Z0-9-]{3,20}")) throw new IllegalArgumentException("El código debe tener entre 3 y 20 caracteres.");
        if (ubicacion.getId() != null) {
            UbicacionInventario existente = ubicacionRepository.findById(ubicacion.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Ubicación no encontrada."));
            if (existente.getTipo() == UbicacionInventario.Tipo.ALMACEN_GENERAL) {
                ubicacion.setTipo(UbicacionInventario.Tipo.ALMACEN_GENERAL);
                ubicacion.setActivo(true);
                ubicacion.setCodigo(existente.getCodigo());
            } else {
                ubicacion.setTipo(existente.getTipo());
                if (ubicacion.getActivo() == null) ubicacion.setActivo(existente.getActivo());
            }
        }
        ubicacion.setNombre(ubicacion.getNombre().trim());
        ubicacion.setCodigo(ubicacion.getCodigo().trim().toUpperCase());
        if (ubicacion.getTipo() == null) ubicacion.setTipo(UbicacionInventario.Tipo.SUCURSAL);
        if (ubicacion.getActivo() == null) ubicacion.setActivo(true);
        ubicacionRepository.findByCodigo(ubicacion.getCodigo()).filter(u -> !u.getId().equals(ubicacion.getId()))
                .ifPresent(u -> { throw new IllegalArgumentException("Ya existe una ubicación con ese código."); });
        ubicacionRepository.findAll().stream()
                .filter(u -> !java.util.Objects.equals(u.getId(), ubicacion.getId()))
                .filter(u -> com.example.acceso.util.IdentidadUbicacion.mismoNombre(u.getNombre(), ubicacion.getNombre()))
                .findFirst().ifPresent(u -> {
                    throw new IllegalArgumentException("Ya existe esta ubicación con el código " + u.getCodigo() + ". Edita el registro existente.");
                });
        UbicacionInventario guardada=ubicacionRepository.save(ubicacion);
        if(auditoria!=null)auditoria.registrar(auditoria.actual(),nueva?"Ubicacion creada":"Ubicacion modificada","ubicacion/"+ubicacion.getId(),antes,datos(ubicacion));
        return guardada;
    }

    @Transactional
    public void cambiarEstado(Long id) {
        UbicacionInventario ubicacion = ubicacionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Sucursal no encontrada."));
        if (ubicacion.getTipo() == UbicacionInventario.Tipo.ALMACEN_GENERAL) {
            throw new IllegalArgumentException("El Almacén General no puede desactivarse.");
        }
        String antes=datos(ubicacion);
        ubicacion.setActivo(!Boolean.TRUE.equals(ubicacion.getActivo()));
        ubicacionRepository.save(ubicacion);
        if(auditoria!=null)auditoria.registrar(auditoria.actual(),"Estado de ubicacion modificado","ubicacion/"+id,antes,datos(ubicacion));
    }

    @Transactional
    public TransferenciaInventario transferir(Long origenId, Long destinoId, Long productoId, Integer cantidad,
                                               String observacion, Usuario usuario) {
        if (origenId == null || destinoId == null || origenId.equals(destinoId)) throw new IllegalArgumentException("Seleccione ubicaciones diferentes.");
        if (cantidad == null || cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor a cero.");
        UbicacionInventario origen = ubicacionRepository.findById(origenId).orElseThrow(() -> new IllegalArgumentException("Origen no encontrado."));
        UbicacionInventario destino = ubicacionRepository.findById(destinoId).orElseThrow(() -> new IllegalArgumentException("Destino no encontrado."));
        Producto producto = productoRepository.findByIdForUpdate(productoId).orElseThrow(() -> new IllegalArgumentException("Producto no encontrado."));
        InventarioUbicacion invOrigen = obtenerOCrear(producto, origen, 0);
        if(origen.getTipo()==UbicacionInventario.Tipo.ALMACEN_GENERAL)invOrigen.setStock(producto.getStock()==null?0:producto.getStock());
        if(origen.getTipo()==UbicacionInventario.Tipo.ALMACEN_GENERAL && reservas!=null && cantidad>reservas.disponible(producto))throw new IllegalArgumentException("El stock esta reservado para pedidos");
        if (invOrigen.getStock() < cantidad) throw new IllegalArgumentException("Stock insuficiente en " + origen.getNombre() + ". Disponible: " + invOrigen.getStock());
        InventarioUbicacion invDestino = obtenerOCrear(producto, destino, 0);
        int stockOrigenAnterior = invOrigen.getStock();
        int stockDestinoAnterior = invDestino.getStock();
        int stockDestinoPosterior=com.example.acceso.util.CantidadStock.sumar(stockDestinoAnterior,cantidad);
        if(lotes!=null)lotes.transferir(producto,origen,destino,cantidad);
        invOrigen.setStock(stockOrigenAnterior - cantidad);
        invDestino.setStock(stockDestinoPosterior);
        inventarioRepository.save(invOrigen);
        inventarioRepository.save(invDestino);
        sincronizarLegacySiAlmacenGeneral(producto, origen, invOrigen.getStock());
        sincronizarLegacySiAlmacenGeneral(producto, destino, invDestino.getStock());
        TransferenciaInventario transferencia = new TransferenciaInventario();
        transferencia.setOrigen(origen); transferencia.setDestino(destino); transferencia.setProducto(producto);
        transferencia.setCantidad(cantidad); transferencia.setUsuario(usuario);
        transferencia.setObservacion(observacion == null || observacion.isBlank() ? null : observacion.trim());
        transferencia = transferenciaRepository.save(transferencia);
        String referencia = "TRF-" + transferencia.getId();
        registrarMovimiento(origen, producto, "SALIDA", "TRANSFERENCIA", cantidad, stockOrigenAnterior,
                invOrigen.getStock(), referencia, observacion, usuario);
        registrarMovimiento(destino, producto, "ENTRADA", "TRANSFERENCIA", cantidad, stockDestinoAnterior,
                invDestino.getStock(), referencia, observacion, usuario);
        if(auditoria!=null)auditoria.registrar(usuario,"Inventario transferido","transferencia/"+transferencia.getId(),AuditoriaService.datos("nombre",producto.getNombre(),"existencias origen",stockOrigenAnterior,"existencias destino",stockDestinoAnterior),AuditoriaService.datos("nombre",producto.getNombre(),"existencias origen",invOrigen.getStock(),"existencias destino",invDestino.getStock(),"origen",origen.getNombre(),"destino",destino.getNombre(),"cantidad",cantidad));
        return transferencia;
    }

    @Transactional
    public void ingresar(Long ubicacionId, Long productoId, Integer cantidad) {
        UbicacionInventario ubicacion = ubicacionRepository.findById(ubicacionId).orElseThrow();
        Producto producto = productoRepository.findByIdForUpdate(productoId).orElseThrow();
        InventarioUbicacion inventario = obtenerOCrear(producto, ubicacion, 0);
        inventario.setStock(com.example.acceso.util.CantidadStock.sumar(inventario.getStock(),cantidad));
        inventarioRepository.save(inventario);
        sincronizarLegacySiAlmacenGeneral(producto, ubicacion, inventario.getStock());
    }

    @Transactional
    public MovimientoUbicacion ajustar(Long ubicacionId, Long productoId, String tipo, String motivo,
                                        Integer cantidad, String observacion, Usuario usuario) {
        if (cantidad == null || cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor a cero.");
        String tipoNormalizado = tipo == null ? "" : tipo.trim().toUpperCase();
        if (!List.of("ENTRADA", "SALIDA").contains(tipoNormalizado)) throw new IllegalArgumentException("Tipo de movimiento inválido.");
        UbicacionInventario ubicacion = ubicacionRepository.findById(ubicacionId).orElseThrow(() -> new IllegalArgumentException("Ubicación no encontrada."));
        Producto producto = productoRepository.findByIdForUpdate(productoId).orElseThrow(() -> new IllegalArgumentException("Producto no encontrado."));
        InventarioUbicacion inventario = obtenerOCrear(producto, ubicacion, 0);
        int anterior = ubicacion.getTipo()==UbicacionInventario.Tipo.ALMACEN_GENERAL ? (producto.getStock()==null?0:producto.getStock()) : inventario.getStock();
        if("SALIDA".equals(tipoNormalizado) && ubicacion.getTipo()==UbicacionInventario.Tipo.ALMACEN_GENERAL && reservas!=null && cantidad>Math.max(0,anterior-reservas.comprometido(producto)))throw new IllegalArgumentException("El stock esta reservado para pedidos");
        if ("SALIDA".equals(tipoNormalizado) && cantidad > anterior) throw new IllegalArgumentException("La salida supera el stock disponible: " + anterior);
        if("SALIDA".equals(tipoNormalizado) && lotes!=null)lotes.salida(producto,ubicacion,cantidad,null,motivo==null?"AJUSTE_SALIDA":motivo);
        int posterior = "ENTRADA".equals(tipoNormalizado) ? com.example.acceso.util.CantidadStock.sumar(anterior,cantidad) : anterior - cantidad;
        inventario.setStock(posterior); inventarioRepository.save(inventario);
        sincronizarLegacySiAlmacenGeneral(producto, ubicacion, posterior);
        MovimientoUbicacion movimiento = new MovimientoUbicacion();
        movimiento.setUbicacion(ubicacion); movimiento.setProducto(producto); movimiento.setTipo(tipoNormalizado);
        movimiento.setMotivo(motivo == null || motivo.isBlank() ? "AJUSTE" : motivo.trim().toUpperCase());
        movimiento.setCantidad(cantidad); movimiento.setStockAnterior(anterior); movimiento.setStockPosterior(posterior);
        movimiento.setReferencia("AJUSTE-MANUAL"); movimiento.setObservacion(observacion == null ? null : observacion.trim());
        movimiento.setUsuario(usuario); MovimientoUbicacion guardado=movimientoRepository.save(movimiento);
        if(auditoria!=null)auditoria.registrar(usuario,"Inventario de sede ajustado","producto/"+productoId+"/ubicacion/"+ubicacionId,AuditoriaService.datos("nombre",producto.getNombre(),"stock",anterior),AuditoriaService.datos("nombre",producto.getNombre(),"stock",posterior,"tipo",tipoNormalizado,"motivo",motivo,"observacion",observacion));
        return guardado;
    }

    @Transactional
    public MovimientoUbicacion ajustar(Long ubicacionId,Long productoId,String tipo,String motivo,Integer cantidad,String observacion,Usuario usuario,String lote,java.time.LocalDate vencimiento) {
        if("ENTRADA".equalsIgnoreCase(tipo)) com.example.acceso.util.IngresoValidator.validar(lote,vencimiento);
        MovimientoUbicacion m=ajustar(ubicacionId,productoId,tipo,motivo,cantidad,observacion,usuario);
        if("ENTRADA".equals(m.getTipo())){m.setLote(lote.trim());m.setFechaVencimiento(vencimiento);if(lotes!=null)lotes.entrada(m.getProducto(),m.getUbicacion(),cantidad,lote,vencimiento);}
        return movimientoRepository.save(m);
    }
    private String datos(UbicacionInventario u){return AuditoriaService.datos("nombre",u.getNombre(),"codigo",u.getCodigo(),"direccion",u.getDireccion(),"telefono",u.getTelefono(),"tipo",u.getTipo(),"activo",u.getActivo());}

    public InventarioUbicacion obtenerOCrear(Producto producto, UbicacionInventario ubicacion, int stockInicial) {
        return inventarioRepository.findByProductoIdAndUbicacionId(producto.getId(), ubicacion.getId()).orElseGet(() -> {
            InventarioUbicacion inv = new InventarioUbicacion(); inv.setProducto(producto); inv.setUbicacion(ubicacion);
            inv.setStock(stockInicial); inv.setStockMinimo(producto.getStockMinimo() != null ? producto.getStockMinimo() : 10);
            return inventarioRepository.save(inv);
        });
    }

    private void sincronizarLegacySiAlmacenGeneral(Producto producto, UbicacionInventario ubicacion, int stock) {
        if (CODIGO_ALMACEN_GENERAL.equals(ubicacion.getCodigo())) { producto.setStock(stock); productoRepository.save(producto); }
    }

    private void registrarMovimiento(UbicacionInventario ubicacion, Producto producto, String tipo, String motivo,
            int cantidad, int anterior, int posterior, String referencia, String observacion, Usuario usuario) {
        MovimientoUbicacion movimiento = new MovimientoUbicacion();
        movimiento.setUbicacion(ubicacion); movimiento.setProducto(producto); movimiento.setTipo(tipo);
        movimiento.setMotivo(motivo); movimiento.setCantidad(cantidad); movimiento.setStockAnterior(anterior);
        movimiento.setStockPosterior(posterior); movimiento.setReferencia(referencia);
        movimiento.setObservacion(observacion == null || observacion.isBlank() ? null : observacion.trim());
        movimiento.setUsuario(usuario); movimientoRepository.save(movimiento);
    }
}
