package com.example.acceso.service;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PromocionServiceTest {
    @Mock PromocionRepository promocionRepository;
    @Mock ConfiguracionDescuentoRepository configuracionRepository;
    @Mock ProductoRepository productoRepository;
    @Mock CategoriaRepository categoriaRepository;
    private PromocionService service;
    private Producto producto;
    private Categoria categoria;

    @BeforeEach
    void preparar() {
        service = new PromocionService(promocionRepository, configuracionRepository,
                productoRepository, categoriaRepository, new BCryptPasswordEncoder());
        categoria = new Categoria();
        categoria.setId(5L);
        producto = new Producto();
        producto.setId(10L);
        producto.setPrecio(100.0);
        producto.setCategoria(categoria);
    }

    @Test
    void aplicaLaPromocionConMayorPorcentaje() {
        when(promocionRepository.findByActivoTrueAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(any(), any()))
                .thenReturn(List.of(promocionCategoria(10), promocionProducto(25)));

        assertEquals(25.0, service.porcentajePara(producto));
        assertEquals(75.0, service.precioPromocional(producto));
    }

    @Test
    void promocionSemanalCalculaSieteDiasDeVigencia() {
        Promocion promocion = promocionProducto(15);
        promocion.setPeriodo("SEMANAL");
        promocion.setFechaFin(null);
        promocion.setFechaInicio(LocalDate.of(2026, 6, 10));
        when(productoRepository.findById(10L)).thenReturn(Optional.of(producto));
        when(promocionRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Promocion guardada = service.guardar(promocion, 10L, null);

        assertEquals(LocalDate.of(2026, 6, 16), guardada.getFechaFin());
    }

    @Test
    void claveSeGuardaCifradaYSeValida() {
        when(configuracionRepository.findById(1L)).thenReturn(Optional.empty());
        when(configuracionRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        service.actualizarClave("4321");
        ArgumentCaptor<ConfiguracionDescuento> captor = ArgumentCaptor.forClass(ConfiguracionDescuento.class);
        verify(configuracionRepository).save(captor.capture());
        assertNotEquals("4321", captor.getValue().getClaveHash());

        when(configuracionRepository.findById(1L)).thenReturn(Optional.of(captor.getValue()));
        assertTrue(service.validarClave("4321"));
        assertFalse(service.validarClave("1234"));
    }

    @Test void editarRespetaLasDosFechas() {
        Promocion p=promocionProducto(15);p.setId(3L);p.setFechaInicio(LocalDate.of(2026,9,10));p.setFechaFin(LocalDate.of(2026,10,2));
        when(promocionRepository.findById(3L)).thenReturn(Optional.of(p));when(productoRepository.findById(10L)).thenReturn(Optional.of(producto));when(promocionRepository.save(any())).thenAnswer(i->i.getArgument(0));
        Promocion guardada=service.guardar(p,10L,null);assertEquals(LocalDate.of(2026,10,2),guardada.getFechaFin());assertEquals("PERSONALIZADO",guardada.getPeriodo());
    }
    @Test void rechazaFinAntesDelInicio() {
        Promocion p=promocionProducto(15);p.setFechaInicio(LocalDate.of(2026,9,10));p.setFechaFin(LocalDate.of(2026,9,9));
        assertThrows(IllegalArgumentException.class,()->service.guardar(p,10L,null));verify(promocionRepository,never()).save(any());
    }
    private Promocion promocionProducto(double porcentaje) {
        Promocion p = base(porcentaje);
        p.setAlcance("PRODUCTO");
        p.setProducto(producto);
        return p;
    }

    private Promocion promocionCategoria(double porcentaje) {
        Promocion p = base(porcentaje);
        p.setAlcance("CATEGORIA");
        p.setCategoria(categoria);
        return p;
    }

    private Promocion base(double porcentaje) {
        Promocion p = new Promocion();
        p.setNombre("Promocion");
        p.setPorcentaje(porcentaje);
        p.setPeriodo("DIARIO");
        p.setFechaInicio(LocalDate.now());
        p.setFechaFin(LocalDate.now());
        p.setActivo(true);
        return p;
    }
}
