package com.example.acceso.service;
import com.example.acceso.dto.DetalleVentaDTO;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class CotizacionService {
    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager entityManager;
    private final CotizacionRepository cotizacionRepository;
    private final CotizacionDetalleRepository detalleRepository;
    private final ProductoRepository productoRepository;
    private final ClienteRepository clienteRepository;

    public CotizacionService(CotizacionRepository cotizacionRepository, CotizacionDetalleRepository detalleRepository,
                             ProductoRepository productoRepository, ClienteRepository clienteRepository) {
        this.cotizacionRepository = cotizacionRepository;
        this.detalleRepository = detalleRepository;
        this.productoRepository = productoRepository;
        this.clienteRepository = clienteRepository;
    }

    public List<Cotizacion> listar(LocalDate desde, LocalDate hasta) {
        if (desde == null && hasta == null) return visibles(cotizacionRepository.findAllByOrderByIdDesc());
        if (desde == null) desde = LocalDate.now().minusYears(5);
        if (hasta == null) hasta = LocalDate.now().plusYears(1);
        return visibles(cotizacionRepository.findByFechaBetweenOrderByIdDesc(desde, hasta));
    }

    public List<Cotizacion> listarActivasVigentes() {
        LocalDate hoy = LocalDate.now();
        return cotizacionRepository.findAllByOrderByIdDesc().stream()
                .filter(c -> "ACTIVA".equalsIgnoreCase(c.getEstado()))
                .filter(c -> c.getFechaVencimiento() == null || !c.getFechaVencimiento().isBefore(hoy))
                .toList();
    }

    public Cotizacion buscarActivaVigente(Long id) {
        Cotizacion cotizacion = buscar(id);
        if (cotizacion == null) throw new IllegalArgumentException("Cotizacion no encontrada");
        if (!"ACTIVA".equalsIgnoreCase(cotizacion.getEstado())) {
            throw new IllegalArgumentException("La cotizacion ya no esta activa");
        }
        if (cotizacion.getFechaVencimiento() != null && cotizacion.getFechaVencimiento().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La cotizacion esta vencida");
        }
        return cotizacion;
    }

    public Cotizacion buscar(Long id) {
        return cotizacionRepository.findById(id).orElse(null);
    }

    public List<CotizacionDetalle> detalles(Cotizacion cotizacion) {
        return detalleRepository.findByCotizacion(cotizacion);
    }

    @Transactional
    public Cotizacion guardar(Usuario usuario, String documento, String nombre, LocalDate vencimiento,
                              String observacion, List<DetalleVentaDTO> detalles) {
        if (detalles == null || detalles.isEmpty()) throw new IllegalArgumentException("Agrega al menos un producto");
        if (documento != null && !documento.isBlank()) {
            documento=documento.trim();
            Cliente cliente=clienteRepository.findByDocumento(documento).orElse(null);
            if(cliente!=null) {
                nombre=cliente.getNombre();
            } else {
                cliente=new Cliente();cliente.setDocumento(documento);
                cliente.setNombre(nombre==null||nombre.isBlank()?"CLIENTE GENERAL":nombre.trim());
                clienteRepository.save(cliente);
            }
        }

        LocalDate hoy = LocalDate.now();
        Cotizacion cotizacion = new Cotizacion();
        cotizacion.setUsuario(usuario);
        cotizacion.setDocumentoCliente(documento);
        cotizacion.setNombreCliente(nombre == null || nombre.isBlank() ? "CLIENTE GENERAL" : nombre.trim());
        cotizacion.setFecha(hoy);
        cotizacion.setFechaVencimiento(vencimiento);
        cotizacion.setObservacion(observacion);
        cotizacion.setEstado("ACTIVA");

        double total = 0;
        for (DetalleVentaDTO item : detalles) {
            Producto producto = productoRepository.findById(item.getProductoId())
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
            if (item.getCantidad() == null || item.getCantidad() <= 0) throw new IllegalArgumentException("Cantidad invalida");
            double precio = producto.getPrecio() != null ? producto.getPrecio() : 0.0;
            CotizacionDetalle detalle = new CotizacionDetalle();
            detalle.setCotizacion(cotizacion);
            detalle.setProducto(producto);
            detalle.setCantidad(item.getCantidad());
            detalle.setPrecioUnitario(precio);
            detalle.setSubtotal(precio * item.getCantidad());
            cotizacion.getDetalles().add(detalle);
            total += detalle.getSubtotal();
        }
        cotizacion.setTotal(total);
        cotizacion = cotizacionRepository.save(cotizacion);
        cotizacion.setNumero(String.format("COT-%s-%05d", hoy.format(DateTimeFormatter.ofPattern("yyyyMM")), cotizacion.getId()));
        return cotizacionRepository.save(cotizacion);
    }

    @Transactional
    public void marcarConvertida(Long id) {
        // La condicion se evalua en la base, incluso si la sesion JPA conserva una lectura anterior.
        if(cotizacionRepository.convertirSiActiva(id,LocalDate.now())!=1)
            throw new IllegalArgumentException("La cotizacion ya fue convertida, esta vencida o no esta disponible.");
        if(entityManager!=null)cotizacionRepository.findById(id).ifPresent(entityManager::refresh);
    }

    public void eliminar(Long id) {
        Cotizacion cotizacion = buscar(id);
        if (cotizacion != null) {
            cotizacion.setEstado("2");
            cotizacionRepository.save(cotizacion);
        }
    }

    private List<Cotizacion> visibles(List<Cotizacion> cotizaciones) {
        return cotizaciones.stream().filter(c -> !"2".equals(c.getEstado())).toList();
    }
}
