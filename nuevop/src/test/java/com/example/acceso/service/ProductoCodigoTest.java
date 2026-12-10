package com.example.acceso.service;

import com.example.acceso.model.Producto;
import com.example.acceso.repository.ProductoRepository;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductoCodigoTest {
    ProductoRepository repo=mock(ProductoRepository.class);
    ProductoService service=new ProductoService(repo);
    @Test void generaCodigoUnicoYLoConservaAlGuardarNuevamente() {
        Producto p=new Producto();p.setPrecio(12.0);service.guardar(p);String codigo=p.getCodigoBarras();
        assertTrue(codigo.matches("NT[A-F0-9]{16}"));
        service.guardar(p);assertEquals(codigo,p.getCodigoBarras());
        Producto otro=new Producto();otro.setPrecio(12.0);service.guardar(otro);assertNotEquals(codigo,otro.getCodigoBarras());
    }
    @Test void conservaCodigoDelFabricanteYRecuperaElActualSiSeEnviaVacio() {
        Producto original=new Producto();original.setPrecio(12.0);original.setId(1L);original.setCodigoBarras("0012345678905");
        service.guardar(original);assertEquals("0012345678905",original.getCodigoBarras());
        Producto editado=new Producto();editado.setPrecio(12.0);editado.setId(1L);
        when(repo.findById(1L)).thenReturn(Optional.of(original));service.guardar(editado);
        assertEquals(original.getCodigoBarras(),editado.getCodigoBarras());
    }
    @Test void validaOfertaCompletaYConAhorro() {
        Producto p=new Producto();p.setPrecio(12.0);p.setOfertaCantidad(3);
        assertThrows(IllegalArgumentException.class,()->service.guardar(p));
        p.setOfertaPrecio(36.0);assertThrows(IllegalArgumentException.class,()->service.guardar(p));
        p.setOfertaPrecio(32.0);assertDoesNotThrow(()->service.guardar(p));
    }
    @Test void generarParaProductoExistenteNoReemplazaSuCodigo() {
        Producto p=new Producto();p.setId(1L);p.setCodigoBarras("001234");
        when(repo.findByIdForUpdate(1L)).thenReturn(Optional.of(p));
        assertEquals("001234",service.asegurarCodigo(1L).getCodigoBarras());verify(repo,never()).save(any());
    }
}
