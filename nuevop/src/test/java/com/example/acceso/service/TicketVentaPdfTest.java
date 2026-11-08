package com.example.acceso.service;

import com.example.acceso.model.*;
import com.example.acceso.repository.LogoConfigRepository;
import com.example.acceso.util.TicketPdf;
import com.itextpdf.kernel.pdf.*;
import com.itextpdf.kernel.pdf.canvas.parser.PdfTextExtractor;
import java.io.ByteArrayInputStream;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TicketVentaPdfTest {
    @Test void boletaYNotaConservanDatosYAnchoDe80mmEnTodasLasPaginas() throws Exception {
        var service = new PdfService();
        var logos = mock(LogoConfigRepository.class);
        when(logos.findAll()).thenReturn(List.of());
        ReflectionTestUtils.setField(service, "logoConfigRepository", logos);
        for (String tipo : List.of("BOLETA", "NOTA DE VENTA")) {
            Venta v = new Venta(); v.setTipoComprobante(tipo); v.setNumeroDocumento("B001-123");
            v.setNombreCliente("Cliente con nombre largo para comprobar el ajuste del ticket");
            v.setTotal(95.0); v.setDescuento(5.0); v.setMetodoPago("EFECTIVO");
            v.setMontoRecibido(100.0); v.setVuelto(5.0);
            List<VentaDetalle> detalles = new ArrayList<>();
            for (int i=0;i<100;i++) {
                Producto p = new Producto(); p.setNombre("Producto número " + i);
                VentaDetalle d = new VentaDetalle(); d.setProducto(p); d.setCantidad(1); d.setPrecioUnitario(1.0); d.setSubtotal(1.0); detalles.add(d);
            }
            try (var pdf = new PdfDocument(new PdfReader(new ByteArrayInputStream(service.generarTicketVenta(v,detalles))))) {
                assertTrue(pdf.getNumberOfPages()>1);
                StringBuilder texto = new StringBuilder();
                for(int i=1;i<=pdf.getNumberOfPages();i++) {
                    assertEquals(TicketPdf.ANCHO,pdf.getPage(i).getPageSize().getWidth(),0.1);
                    texto.append(PdfTextExtractor.getTextFromPage(pdf.getPage(i)));
                }
                for(String esperado:List.of(tipo,"B001-123","Producto número 99","TOTAL: S/ 95.00","Vuelto: S/ 5.00")) assertTrue(texto.toString().contains(esperado),esperado);
            }
        }
    }
    @Test void ticketAdmiteVentaHistoricaSinDetalle() throws Exception {
        var service = new PdfService(); var logos=mock(LogoConfigRepository.class);
        when(logos.findAll()).thenReturn(List.of()); ReflectionTestUtils.setField(service,"logoConfigRepository",logos);
        Venta v=new Venta(); v.setTotal(12.0);
        byte[] bytes = service.generarTicketVenta(v,List.of());
        try(var pdf=new PdfDocument(new PdfReader(new ByteArrayInputStream(bytes)))) {
            assertTrue(PdfTextExtractor.getTextFromPage(pdf.getPage(1)).contains("TOTAL: S/ 12.00"));
        }
    }
}
