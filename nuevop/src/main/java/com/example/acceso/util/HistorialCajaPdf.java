package com.example.acceso.util;

import com.example.acceso.service.HistorialCajaService.Reporte;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.UnitValue;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;

public final class HistorialCajaPdf {
    private static final DeviceRgb VERDE = new DeviceRgb(37, 78, 59);
    private HistorialCajaPdf() {}

    public static byte[] ticket(Reporte r) {
        try (var t = new TicketPdf("Natural Time | Caja #" + r.caja().id())) {
            var c = r.caja();
            t.dato("Tienda", c.tienda()); t.dato("Fecha", c.fecha()); t.dato("Turno", c.turno());
            t.dato("Estado", c.abierta() ? "Abierta" : "Cerrada");
            t.dato("Responsable", c.responsable()); t.dato("Operador", c.operador());
            t.seccion("Resumen y arqueo");
            t.dinero("Ventas originales", r.totalVentas()); t.dinero("Notas de crédito", r.totalNotas());
            t.dinero("Venta neta", r.ventaNeta()); t.dinero("Inicial", c.inicial());
            t.dinero("Efectivo calculado", r.efectivoCalculado()); t.dinero("Esperado al cierre", c.esperado());
            t.dinero("Contado", c.contado()); t.dinero("Diferencia", c.diferencia());
            t.dato("Cierre", c.cierre()); t.dato("Observación", c.observacion());
            for (String aviso : r.avisos()) t.dato("Aviso", aviso);
            t.seccion("Ventas por comprobante");
            if (r.ventas().isEmpty()) t.texto("Sin registros.");
            for (var v : r.ventas()) {
                t.dato("Comprobante", v.comprobante()); t.dato("Fecha", v.fecha()); t.dato("Hora", v.hora());
                t.dato("Cliente", v.cliente()); t.dato("Vendedor", v.vendedor()); t.dato("Estado", v.estado());
                t.dinero("Subtotal", v.subtotal()); t.dinero("Descuento", v.descuento()); t.dinero("Total", v.total());
            }
            t.seccion("Productos vendidos");
            t.texto("Importes después de descuentos, antes de notas de crédito.");
            for (var p : r.productos()) {
                t.dato("Comprobante", p.comprobante()); t.dato("Producto", p.producto()); t.dato("Cantidad", p.cantidad());
                t.dinero("Precio original", p.precio()); t.dinero("Importe original", p.bruto()); t.dinero("Con descuento", p.importe());
            }
            t.seccion("Cobros por medio"); t.texto("Recibido y vuelto no son ingresos adicionales.");
            for (var p : r.pagos()) {
                t.dato("Comprobante", p.comprobante()); t.dato("Medio", p.metodo()); t.dinero("Aplicado", p.importe());
                t.dinero("Recibido", p.recibido()); t.dinero("Vuelto", p.vuelto()); t.dato("Referencia", p.referencia());
            }
            t.seccion("Totales por medio"); r.porMedio().forEach(t::dinero);
            t.seccion("Movimientos de efectivo");
            if (r.movimientos().isEmpty()) t.texto("Sin registros.");
            for (var m : r.movimientos()) {
                t.dato("Fecha", m.fecha()); t.dato("Tipo", m.tipo()); t.dinero("Monto", m.monto());
                t.dato("Motivo", m.motivo()); t.dato("Usuario", m.usuario());
            }
            t.seccion("Notas de crédito"); t.texto("No confirman por sí solas la devolución del dinero.");
            if (r.notas().isEmpty()) t.texto("Sin registros.");
            for (var n : r.notas()) {
                t.dato("Nota", n.numero()); t.dato("Comprobante", n.comprobante()); t.dato("Fecha", n.fecha());
                t.dato("Motivo", n.motivo()); t.dinero("Total", n.total());
            }
            return t.terminar();
        }
    }

    public static byte[] crear(Reporte r) {
        var salida = new ByteArrayOutputStream();
        try (var pdf = new PdfDocument(new PdfWriter(salida));
             var doc = new Document(pdf, PageSize.A4.rotate())) {
            doc.setMargins(30, 30, 30, 30);
            doc.setFontSize(9);
            pdf.getDocumentInfo().setTitle("Historial de caja #" + r.caja().id()).setAuthor("Natural Time");
            var c = r.caja();
            doc.add(new Paragraph("Natural Time | Caja #" + c.id()).setBold().setFontSize(20).setFontColor(VERDE));
            doc.add(new Paragraph(c.tienda() + " | " + c.fecha() + " | Turno " + c.turno() + " | " + (c.abierta() ? "Abierta" : "Cerrada")));
            doc.add(new Paragraph("Responsable: " + c.responsable() + " | Operador: " + c.operador()));
            doc.add(new Paragraph("Ventas originales: S/ " + valor(r.totalVentas()) + " | Notas de crédito: S/ " + valor(r.totalNotas()) + " | Venta neta: S/ " + valor(r.ventaNeta())));
            titulo(doc, "Arqueo y cierre");
            Table arqueo = tabla("Inicial", "Efectivo calculado", "Esperado al cierre", "Contado", "Diferencia");
            fila(arqueo, c.inicial(), r.efectivoCalculado(), c.esperado(), c.contado(), c.diferencia());
            doc.add(arqueo);
            doc.add(new Paragraph("Cierre: " + valor(c.cierre()) + " | Observación: " + valor(c.observacion())));
            for (String aviso : r.avisos()) doc.add(new Paragraph("Aviso: " + aviso).setFontColor(VERDE));

            titulo(doc, "Ventas por comprobante");
            Table ventas = tabla("Comprobante", "Fecha / hora", "Cliente", "Vendedor", "Estado", "Subtotal", "Descuento", "Total (S/)");
            for (var v : r.ventas()) fila(ventas, v.comprobante(), valor(v.fecha()) + " " + valor(v.hora()), v.cliente(), v.vendedor(), v.estado(), v.subtotal(), v.descuento(), v.total());
            agregar(doc, ventas, r.ventas().isEmpty());

            titulo(doc, "Productos vendidos");
            doc.add(new Paragraph("Importes después de descuentos y antes de notas de crédito. Montos en soles."));
            Table productos = tabla("Comprobante", "Producto", "Cantidad", "Precio original", "Importe original", "Con descuento");
            for (var p : r.productos()) fila(productos, p.comprobante(), p.producto(), p.cantidad(), p.precio(), p.bruto(), p.importe());
            agregar(doc, productos, r.productos().isEmpty());

            titulo(doc, "Cobros por medio de pago (S/)");
            doc.add(new Paragraph("El monto recibido y el vuelto no son ingresos adicionales."));
            Table pagos = tabla("Comprobante", "Medio", "Importe aplicado", "Recibido", "Vuelto", "Referencia");
            for (var p : r.pagos()) fila(pagos, p.comprobante(), p.metodo(), p.importe(), p.recibido(), p.vuelto(), p.referencia());
            agregar(doc, pagos, r.pagos().isEmpty());
            Table medios = tabla("Medio", "Total aplicado (S/)");
            r.porMedio().forEach((medio, monto) -> fila(medios, medio, monto));
            agregar(doc, medios, r.porMedio().isEmpty());

            titulo(doc, "Movimientos de efectivo (S/)");
            Table movimientos = tabla("Fecha", "Tipo", "Monto", "Motivo", "Usuario");
            for (var m : r.movimientos()) fila(movimientos, m.fecha(), m.tipo(), m.monto(), m.motivo(), m.usuario());
            agregar(doc, movimientos, r.movimientos().isEmpty());

            titulo(doc, "Notas de crédito (S/)");
            doc.add(new Paragraph("Una nota de crédito no confirma por sí sola la devolución del dinero."));
            Table notas = tabla("Nota", "Comprobante", "Fecha", "Motivo", "Total");
            for (var n : r.notas()) fila(notas, n.numero(), n.comprobante(), n.fecha(), n.motivo(), n.total());
            agregar(doc, notas, r.notas().isEmpty());
        }
        return salida.toByteArray();
    }

    private static String valor(Object valor) {
        if (valor == null) return "Sin registrar";
        return valor instanceof BigDecimal monto ? monto.toPlainString() : valor.toString();
    }
    private static void titulo(Document doc, String texto) {
        doc.add(new Paragraph(texto).setBold().setFontSize(12).setFontColor(VERDE).setMarginTop(14).setKeepWithNext(true));
    }
    private static Table tabla(String... columnas) {
        Table tabla = new Table(UnitValue.createPercentArray(columnas.length)).useAllAvailableWidth();
        for (String columna : columnas) tabla.addHeaderCell(new Cell().add(new Paragraph(columna).setBold()).setBackgroundColor(VERDE).setFontColor(ColorConstants.WHITE).setPadding(6));
        return tabla;
    }
    private static void fila(Table tabla, Object... valores) {
        for (Object valor : valores) tabla.addCell(new Cell().add(new Paragraph(valor(valor))).setPadding(5));
    }
    private static void agregar(Document doc, Table tabla, boolean vacia) {
        if (vacia) tabla.addCell(new Cell(1, tabla.getNumberOfColumns()).add(new Paragraph("Sin registros.")));
        doc.add(tabla);
    }
}
