package com.example.acceso.service;

import com.example.acceso.model.Producto;
import com.itextpdf.barcodes.Barcode128;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.*;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.*;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.util.Locale;

@Service
public class EtiquetaProductoService {
    public byte[] generar(Producto producto) {
        String codigo=producto.getCodigoBarras();
        if(codigo==null || !codigo.matches("[\\x20-\\x7E]{1,64}"))
            throw new IllegalArgumentException("La etiqueta requiere un código de barras válido con letras, números o signos básicos.");
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(PdfDocument pdf=new PdfDocument(new PdfWriter(bytes)); Document doc=new Document(pdf,new PageSize(227,142))) {
            doc.setMargins(8,12,8,12);
            String nombre=producto.getNombre()==null?"Producto":producto.getNombre();
            if(nombre.length()>65) nombre=nombre.substring(0,62)+"...";
            doc.add(new Paragraph(nombre).setBold().setFontSize(9).setMultipliedLeading(1).setTextAlignment(TextAlignment.CENTER).setMargin(0));
            doc.add(new Paragraph(String.format(Locale.US,"S/ %.2f",producto.getPrecio())).setBold().setFontSize(15).setTextAlignment(TextAlignment.CENTER).setMargin(0));
            Barcode128 barcode=new Barcode128(pdf);barcode.setCodeType(Barcode128.CODE128);barcode.setCode(codigo);
            barcode.setBarHeight(34);barcode.setSize(8);
            Image imagen=new Image(barcode.createFormXObject(pdf));imagen.scaleToFit(203,52);imagen.setHorizontalAlignment(HorizontalAlignment.CENTER);
            doc.add(imagen);
            if(producto.getOfertaCantidad()!=null && producto.getOfertaPrecio()!=null)
                doc.add(new Paragraph(String.format(Locale.US,"%d por S/ %.2f",producto.getOfertaCantidad(),producto.getOfertaPrecio()))
                    .setFontSize(9).setBold().setTextAlignment(TextAlignment.CENTER).setMargin(0));
        }
        return bytes.toByteArray();
    }
}
