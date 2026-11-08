package com.example.acceso.util;

import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.properties.TextAlignment;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;

/** PDF para papel térmico de 80 mm, con continuación en páginas del mismo ancho. */
public final class TicketPdf implements AutoCloseable {
    public static final float ANCHO = 80 * 72f / 25.4f;
    private final ByteArrayOutputStream salida = new ByteArrayOutputStream();
    private final Document documento;
    private Table datos;

    public TicketPdf(String titulo) {
        var pdf = new PdfDocument(new PdfWriter(salida));
        pdf.getDocumentInfo().setTitle(titulo).setAuthor("Natural Time");
        documento = new Document(pdf, new PageSize(ANCHO, 280 * 72f / 25.4f));
        documento.setMargins(12, 12, 12, 12);
        documento.setFontSize(9);
        documento.add(new Paragraph(titulo).setBold().setFontSize(12).setTextAlignment(TextAlignment.CENTER));
    }
    public void texto(String texto) {
        cerrarTabla();
        documento.add(new Paragraph(texto).setMarginTop(0).setMarginBottom(4));
    }
    public void dato(String etiqueta, Object valor) {
        if (datos == null) datos = new Table(UnitValue.createPercentArray(new float[]{46,54})).useAllAvailableWidth().setFontSize(8);
        datos.addCell(celda(etiqueta + ":").setBold().setBackgroundColor(new com.itextpdf.kernel.colors.DeviceRgb(242,242,242)));
        datos.addCell(celda(valor == null ? "Sin registrar" : valor.toString()));
    }
    public void dinero(String etiqueta, Number valor) {
        dato(etiqueta, valor == null ? "Sin registrar" : "S/ " + new BigDecimal(valor.toString()).setScale(2, java.math.RoundingMode.HALF_UP).toPlainString());
    }
    public void seccion(String titulo) {
        cerrarTabla();
        documento.add(new Paragraph(titulo).setBold().setMarginTop(9).setMarginBottom(5).setKeepWithNext(true));
    }
    public void productos(java.util.List<java.util.List<String>> filas) {
        cerrarTabla();
        Table tabla = new Table(UnitValue.createPercentArray(new float[]{40,12,24,24})).useAllAvailableWidth().setFontSize(7);
        for(String titulo : java.util.List.of("Producto", "Cant.", "P. unit.", "Importe"))
            tabla.addHeaderCell(celda(titulo).setBold().setBackgroundColor(new com.itextpdf.kernel.colors.DeviceRgb(230,230,230)));
        for(var fila : filas) for(int i=0;i<fila.size();i++)
            tabla.addCell(celda(fila.get(i)).setTextAlignment(i==0 ? TextAlignment.LEFT : TextAlignment.RIGHT));
        documento.add(tabla);
    }
    private static Cell celda(String texto) {
        return new Cell().add(new Paragraph(texto).setMargin(0)).setPadding(3)
            .setBorder(new SolidBorder(ColorConstants.GRAY,0.4f));
    }
    private void cerrarTabla() {
        if(datos != null) { documento.add(datos); datos = null; }
    }
    public byte[] terminar() {
        close();
        return salida.toByteArray();
    }
    @Override public void close() { cerrarTabla(); documento.close(); }
}
