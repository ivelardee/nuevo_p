package com.example.acceso.service;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
public class PromocionService {
    private final PromocionRepository promocionRepository;
    private final ConfiguracionDescuentoRepository configuracionRepository;
    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public PromocionService(PromocionRepository promocionRepository,
                            ConfiguracionDescuentoRepository configuracionRepository,
                            ProductoRepository productoRepository, CategoriaRepository categoriaRepository,
                            BCryptPasswordEncoder passwordEncoder) {
        this.promocionRepository = promocionRepository;
        this.configuracionRepository = configuracionRepository;
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<Promocion> listar() {
        return promocionRepository.findAll().stream()
                .filter(p -> p.getEstado() == null || p.getEstado() != 2)
                .sorted(Comparator.comparing(Promocion::getFechaInicio).reversed())
                .toList();
    }

    @Transactional
    public Promocion guardar(Promocion promocion, Long productoId, Long categoriaId) {
        promocion.setNombre(limpiar(promocion.getNombre()));
        promocion.setAlcance(normalizar(promocion.getAlcance()));
        promocion.setPeriodo(normalizar(promocion.getPeriodo()));
        if (promocion.getNombre() == null || promocion.getNombre().length() > 120) {
            throw new IllegalArgumentException("Ingrese un nombre de promocion valido.");
        }
        if (promocion.getPorcentaje() == null || !Double.isFinite(promocion.getPorcentaje())
                || promocion.getPorcentaje() <= 0 || promocion.getPorcentaje() >= 100) {
            throw new IllegalArgumentException("El porcentaje debe ser mayor a 0 y menor a 100.");
        }
        if (!List.of("DIARIO", "SEMANAL", "PERSONALIZADO").contains(promocion.getPeriodo())) {
            throw new IllegalArgumentException("Seleccione un periodo valido.");
        }
        if (promocion.getFechaInicio() == null) throw new IllegalArgumentException("Seleccione la fecha de inicio.");
        if (promocion.getFechaFin() == null) {
            if ("PERSONALIZADO".equals(promocion.getPeriodo())) throw new IllegalArgumentException("Seleccione la fecha de fin.");
            promocion.setFechaFin("DIARIO".equals(promocion.getPeriodo()) ? promocion.getFechaInicio() : promocion.getFechaInicio().plusDays(6));
        }
        if (promocion.getFechaFin().isBefore(promocion.getFechaInicio())) throw new IllegalArgumentException("La fecha de fin no puede ser anterior al inicio.");
        long dias = java.time.temporal.ChronoUnit.DAYS.between(promocion.getFechaInicio(), promocion.getFechaFin());
        promocion.setPeriodo(dias == 0 ? "DIARIO" : dias == 6 ? "SEMANAL" : "PERSONALIZADO");
        if (promocion.getId() != null) {
            Promocion anterior = promocionRepository.findById(promocion.getId()).orElseThrow(() -> new IllegalArgumentException("Promoción no encontrada."));
            promocion.setEstado(anterior.getEstado());
        }
        promocion.setProducto(null);
        promocion.setCategoria(null);
        if ("PRODUCTO".equals(promocion.getAlcance())) {
            promocion.setProducto(productoRepository.findById(productoId)
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado.")));
        } else if ("CATEGORIA".equals(promocion.getAlcance())) {
            promocion.setCategoria(categoriaRepository.findById(categoriaId)
                    .orElseThrow(() -> new IllegalArgumentException("Categoria no encontrada.")));
        } else {
            throw new IllegalArgumentException("Seleccione producto o categoria.");
        }
        if (promocion.getActivo() == null) promocion.setActivo(true);
        return promocionRepository.save(promocion);
    }

    public void cambiarEstado(Long id) {
        Promocion promocion = promocionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Promocion no encontrada."));
        promocion.setActivo(!Boolean.TRUE.equals(promocion.getActivo()));
        promocionRepository.save(promocion);
    }

    public void eliminar(Long id) {
        Promocion promocion = promocionRepository.findById(id).orElse(null);
        if (promocion != null) {
            promocion.setEstado(2);
            promocion.setActivo(false);
            promocionRepository.save(promocion);
        }
    }

    public List<Promocion> activasHoy() {
        LocalDate hoy = LocalDate.now();
        return promocionRepository.findByActivoTrueAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(hoy, hoy)
                .stream().filter(p -> p.getEstado() == null || p.getEstado() != 2).toList();
    }

    public Promocion promocionPara(Producto producto) {
        if (producto == null) return null;
        return activasHoy().stream()
                .filter(p -> aplica(p, producto))
                .max(Comparator.comparing(Promocion::getPorcentaje))
                .orElse(null);
    }

    public double precioPromocional(Producto producto) {
        double precio = producto != null && producto.getPrecio() != null ? producto.getPrecio() : 0;
        Promocion promocion = promocionPara(producto);
        return promocion == null ? precio : redondear(precio * (1 - promocion.getPorcentaje() / 100.0));
    }

    public double porcentajePara(Producto producto) {
        Promocion promocion = promocionPara(producto);
        return promocion == null ? 0 : promocion.getPorcentaje();
    }

    public boolean validarClave(String clave) {
        return configuracionRepository.findById(1L)
                .filter(c -> clave != null && passwordEncoder.matches(clave, c.getClaveHash()))
                .isPresent();
    }

    public void actualizarClave(String clave) {
        if (clave == null || clave.length() < 4 || clave.length() > 30) {
            throw new IllegalArgumentException("La clave debe tener entre 4 y 30 caracteres.");
        }
        ConfiguracionDescuento configuracion = configuracionRepository.findById(1L)
                .orElseGet(ConfiguracionDescuento::new);
        configuracion.setClaveHash(passwordEncoder.encode(clave));
        configuracionRepository.save(configuracion);
    }

    private boolean aplica(Promocion promocion, Producto producto) {
        if ("PRODUCTO".equals(promocion.getAlcance())) {
            return promocion.getProducto() != null && promocion.getProducto().getId().equals(producto.getId());
        }
        return promocion.getCategoria() != null && producto.getCategoria() != null
                && promocion.getCategoria().getId().equals(producto.getCategoria().getId());
    }

    private String normalizar(String valor) { return valor == null ? "" : valor.trim().toUpperCase(); }
    private String limpiar(String valor) { return valor == null || valor.isBlank() ? null : valor.trim().replaceAll("\\s+", " "); }
    private double redondear(double valor) { return Math.round(valor * 100.0) / 100.0; }
}
