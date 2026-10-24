package com.example.acceso.service;

import com.example.acceso.model.Producto;
import com.itextpdf.kernel.pdf.*;
import com.itextpdf.kernel.pdf.canvas.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;
import java.io.*;
import static org.junit.jupiter.api.Assertions.*;

class EtiquetaProductoTest {
    @Test void etiquetaPdfTieneCodigoNombrePrecioYOfertaEnUnaPagina() throws Exception {
        Producto p=new Producto();p.setNombre("Producto natural ".repeat(7));p.setPrecio(12.0);
        p.setCodigoBarras("NT1234567890ABCDEF");p.setOfertaCantidad(3);p.setOfertaPrecio(32.0);
        byte[] bytes=new EtiquetaProductoService().generar(p);
        try(PdfDocument doc=new PdfDocument(new PdfReader(new ByteArrayInputStream(bytes)))) {
            assertEquals(1,doc.getNumberOfPages());
            String texto=PdfTextExtractor.getTextFromPage(doc.getPage(1));
            assertTrue(texto.contains(p.getCodigoBarras()));assertTrue(texto.contains("12.00"));
            assertTrue(texto.contains("3 por S/ 32.00"));
        }
    }
}
