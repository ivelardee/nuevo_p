package com.example.acceso.service;

import com.example.acceso.model.LogoConfig;
import com.example.acceso.model.Cotizacion;
import com.example.acceso.model.CotizacionDetalle;
import com.example.acceso.model.Venta;
import com.example.acceso.model.VentaPago;
import com.example.acceso.model.VentaDetalle;
import com.example.acceso.repository.LogoConfigRepository;
import com.itextpdf.io.image.ImageData;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.layout.properties.VerticalAlignment;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class PdfService {

    private static final DeviceRgb VERDE = new DeviceRgb(8, 122, 66);
    private static final DeviceRgb VERDE_CLARO = new DeviceRgb(235, 248, 240);
    private static final DeviceRgb GRIS_TEXTO = new DeviceRgb(82, 94, 107);
    private static final DeviceRgb GRIS_LINEA = new DeviceRgb(219, 228, 237);
    private static final DeviceRgb GRIS_FONDO = new DeviceRgb(247, 249, 251);

    @Autowired
    private LogoConfigRepository logoConfigRepository;

    @Value("${file.upload-dir-logo:imagenes/logo}")
    private String logoDir;

    public byte[] generarFacturaVenta(Venta venta, List<VentaDetalle> detalles) throws Exception {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        PdfWriter pdfWriter = new PdfWriter(outputStream);
        PdfDocument pdfDocument = new PdfDocument(pdfWriter);
        pdfDocument.setDefaultPageSize(PageSize.A4);
        Document document = new Document(pdfDocument);
        document.setMargins(32, 34, 30, 34);

        LogoConfig logoConfig = logoConfigRepository.findAll().stream().findFirst().orElse(null);
        agregarEncabezado(document, venta, logoConfig);
        agregarDatosVenta(document, venta);
        double subtotalGeneral = agregarDetalleProductos(document, venta, detalles);
        agregarTotales(document, venta, subtotalGeneral);
        agregarPie(document);

        document.close();
        return outputStream.toByteArray();
    }

    public byte[] generarTicketVenta(Venta venta, List<VentaDetalle> detalles) {
        LogoConfig logo = logoConfigRepository.findAll().stream().findFirst().orElse(null);
        String empresa = logo != null ? valor(logo.getNombreEmpresa(), "Natural Time") : "Natural Time";
        try (var t = new com.example.acceso.util.TicketPdf(empresa)) {
            String tipo = valor(venta.getTipoComprobante(), "NOTA DE VENTA").replace('_', ' ');
            t.seccion(tipo.toUpperCase(java.util.Locale.ROOT));
            t.dato("Comprobante", venta.getNumeroDocumento()); t.dato("Fecha", venta.getFecha()); t.dato("Hora", venta.getHora());
            t.dato("Cliente", valor(venta.getNombreCliente(), "CLIENTE GENERAL"));
            t.dato("Documento", venta.getDocumentoCliente()); t.dato("Estado", venta.getEstado());
            t.seccion("Productos");
            var filasProductos = new java.util.ArrayList<List<String>>();
            double subtotal = 0;
            if (detalles != null && !detalles.isEmpty()) {
                for (var d : detalles) {
                    int cantidad = d.getCantidad() == null ? 0 : d.getCantidad();
                    double precio = d.getPrecioUnitario() == null ? 0 : d.getPrecioUnitario();
                    double importe = d.getSubtotal() == null ? cantidad * precio : d.getSubtotal();
                    filasProductos.add(List.of(d.getProducto() == null ? "Producto" : valor(d.getProducto().getNombre(),"Producto"), String.valueOf(cantidad), moneda(precio), moneda(importe)));
                    subtotal += importe;
                }
            } else {
                int cantidad = venta.getCantidad() == null ? 0 : venta.getCantidad();
                double precio = venta.getPrecioVenta() == null ? 0 : venta.getPrecioVenta();
                subtotal = venta.getSubtotal() == null ? cantidad * precio : venta.getSubtotal();
                filasProductos.add(List.of(venta.getProducto() == null ? "Venta sin detalle histórico" : valor(venta.getProducto().getNombre(),"Producto"),String.valueOf(cantidad),moneda(precio),moneda(subtotal)));
            }
            t.productos(filasProductos);
            t.seccion("Totales"); t.dinero("Subtotal", subtotal); t.dinero("Descuento", venta.getDescuento());
            t.dinero("TOTAL", venta.getTotal() == null ? subtotal : venta.getTotal());
            t.dato("Forma de pago", venta.getFormaPago());
            if (venta.getPagos().isEmpty()) t.dato("Medio de pago", venta.getMetodoPago());
            else for (var pago : venta.getPagos()) {
                t.dinero(pago.getMetodo(), pago.getMonto()); t.dinero("Recibido", pago.getRecibido()); t.dato("Referencia", pago.getReferencia());
            }
            t.dinero("Recibido total", venta.getMontoRecibido()); t.dinero("Vuelto", venta.getVuelto());
            t.dinero("Saldo pendiente", venta.getDeuda());
            if (venta.getNota() != null && !venta.getNota().isBlank()) t.dato("Observación", venta.getNota());
            t.texto("Gracias por su compra.");
            return t.terminar();
        }
    }

    public byte[] generarCotizacion(Cotizacion cotizacion, List<CotizacionDetalle> detalles) throws Exception {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        PdfDocument pdfDocument = new PdfDocument(new PdfWriter(outputStream));
        pdfDocument.setDefaultPageSize(PageSize.A4);
        Document document = new Document(pdfDocument);
        document.setMargins(32, 34, 30, 34);

        document.add(new Paragraph("COTIZACION").setFontSize(20).setBold().setFontColor(VERDE)
                .setTextAlignment(TextAlignment.CENTER));
        document.add(new Paragraph(valor(cotizacion.getNumero(), "S/N")).setFontSize(11).setBold()
                .setTextAlignment(TextAlignment.CENTER).setMarginBottom(18));

        Table info = new Table(UnitValue.createPercentArray(new float[]{20, 30, 20, 30}))
                .setWidth(UnitValue.createPercentValue(100)).setMarginBottom(18);
        info.addCell(label("CLIENTE"));
        info.addCell(value(valor(cotizacion.getNombreCliente(), "CLIENTE GENERAL")));
        info.addCell(label("DNI/RUC"));
        info.addCell(value(valor(cotizacion.getDocumentoCliente(), "-")));
        info.addCell(label("FECHA"));
        info.addCell(value(cotizacion.getFecha() != null ? cotizacion.getFecha().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "-"));
        info.addCell(label("VENCE"));
        info.addCell(value(cotizacion.getFechaVencimiento() != null ? cotizacion.getFechaVencimiento().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "-"));
        document.add(info);

        Table table = new Table(UnitValue.createPercentArray(new float[]{8, 42, 14, 18, 18}))
                .setWidth(UnitValue.createPercentValue(100)).setMarginBottom(16);
        table.addHeaderCell(header("Item"));
        table.addHeaderCell(header("Producto"));
        table.addHeaderCell(header("Cant."));
        table.addHeaderCell(header("P. Unit."));
        table.addHeaderCell(header("Subtotal"));
        int item = 1;
        for (CotizacionDetalle detalle : detalles) {
            table.addCell(body(String.valueOf(item++), TextAlignment.CENTER));
            table.addCell(body(detalle.getProducto() != null ? detalle.getProducto().getNombre() : "Producto", TextAlignment.LEFT));
            table.addCell(body(String.valueOf(detalle.getCantidad()), TextAlignment.CENTER));
            table.addCell(body(moneda(detalle.getPrecioUnitario()), TextAlignment.RIGHT));
            table.addCell(body(moneda(detalle.getSubtotal()), TextAlignment.RIGHT));
        }
        document.add(table);
        document.add(new Paragraph("TOTAL: " + moneda(cotizacion.getTotal() != null ? cotizacion.getTotal() : 0))
                .setBold().setFontSize(14).setFontColor(VERDE).setTextAlignment(TextAlignment.RIGHT));
        if (cotizacion.getObservacion() != null && !cotizacion.getObservacion().isBlank()) {
            document.add(new Paragraph("Observacion").setBold().setFontColor(VERDE).setMarginTop(16));
            document.add(new Paragraph(cotizacion.getObservacion()).setFontSize(9).setFontColor(GRIS_TEXTO));
        }
        document.add(new Paragraph("Esta cotizacion no descuenta stock ni constituye comprobante de pago.")
                .setFontSize(8).setFontColor(GRIS_TEXTO).setTextAlignment(TextAlignment.CENTER).setMarginTop(24));
        document.close();
        return outputStream.toByteArray();
    }

    private void agregarEncabezado(Document document, Venta venta, LogoConfig logoConfig) {
        Table header = new Table(UnitValue.createPercentArray(new float[]{28, 44, 28}));
        header.setWidth(UnitValue.createPercentValue(100));
        header.setMarginBottom(20);

        Cell logoCell = new Cell().setBorder(Border.NO_BORDER).setVerticalAlignment(VerticalAlignment.MIDDLE);
        Path logoPath = resolverLogo(logoConfig);
        if (logoPath != null) {
            try {
                ImageData imageData = ImageDataFactory.create(logoPath.toString());
                Image logo = new Image(imageData).setMaxWidth(110).setMaxHeight(70);
                logoCell.add(logo);
            } catch (Exception ignored) {
                logoCell.add(new Paragraph(""));
            }
        }
        header.addCell(logoCell);

        String empresa = logoConfig != null && logoConfig.getNombreEmpresa() != null && !logoConfig.getNombreEmpresa().isBlank()
                ? logoConfig.getNombreEmpresa()
                : "NATURAL TIME";
        Cell companyCell = new Cell()
                .setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.LEFT)
                .setVerticalAlignment(VerticalAlignment.MIDDLE)
                .add(new Paragraph(empresa.toUpperCase()).setFontSize(20).setBold().setFontColor(VERDE))
                .add(new Paragraph("Venta de productos naturales").setFontSize(10).setFontColor(GRIS_TEXTO))
                .add(new Paragraph("Gracias por confiar en nosotros").setFontSize(9).setFontColor(GRIS_TEXTO));
        header.addCell(companyCell);

        Cell voucherCell = new Cell()
                .setBorder(new SolidBorder(VERDE, 1.2f))
                .setBackgroundColor(VERDE_CLARO)
                .setPadding(12)
                .setTextAlignment(TextAlignment.CENTER)
                .setVerticalAlignment(VerticalAlignment.MIDDLE)
                .add(new Paragraph("NOTA").setFontSize(10).setBold().setFontColor(VERDE))
                .add(new Paragraph("DE VENTA").setFontSize(14).setBold().setFontColor(VERDE))
                .add(new Paragraph("Nro " + valor(venta.getNumeroDocumento(), "S/N")).setFontSize(9).setBold().setFontColor(GRIS_TEXTO));
        header.addCell(voucherCell);
        document.add(header);
    }

    private void agregarDatosVenta(Document document, Venta venta) {
        document.add(new Paragraph("Datos de la venta")
                .setFontSize(11)
                .setBold()
                .setFontColor(VERDE)
                .setMarginBottom(7));

        Table info = new Table(UnitValue.createPercentArray(new float[]{17, 33, 17, 33}));
        info.setWidth(UnitValue.createPercentValue(100));
        info.setMarginBottom(20);

        String fecha = venta.getFecha() != null
                ? venta.getFecha().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + (venta.getHora() != null ? " " + venta.getHora() : "")
                : LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String cliente = valor(venta.getNombreCliente(), "CLIENTE GENERAL");
        String documento = valor(venta.getDocumentoCliente(), "-");
        String vendedor = venta.getUsuario() != null ? valor(venta.getUsuario().getNombre(), "Sistema") : "Sistema";

        info.addCell(label("FECHA"));
        info.addCell(value(fecha));
        info.addCell(label("COMPROBANTE"));
        info.addCell(value(valor(venta.getNumeroDocumento(), "S/N")));
        info.addCell(label("CLIENTE"));
        info.addCell(valueSpan(cliente, 3));
        info.addCell(label("DNI/RUC"));
        info.addCell(value(documento));
        info.addCell(label("VENDEDOR"));
        info.addCell(value(vendedor));
        document.add(info);
    }

    private double agregarDetalleProductos(Document document, Venta venta, List<VentaDetalle> detalles) {
        document.add(new Paragraph("Detalle de productos")
                .setFontSize(11)
                .setBold()
                .setFontColor(VERDE)
                .setMarginBottom(7));

        Table table = new Table(UnitValue.createPercentArray(new float[]{8, 42, 14, 18, 18}));
        table.setWidth(UnitValue.createPercentValue(100));
        table.setMarginBottom(16);

        table.addHeaderCell(header("Item"));
        table.addHeaderCell(header("Producto"));
        table.addHeaderCell(header("Cant."));
        table.addHeaderCell(header("P. Unit."));
        table.addHeaderCell(header("Subtotal"));

        int item = 1;
        double subtotalGeneral = 0;
        if (detalles != null && !detalles.isEmpty()) {
            for (VentaDetalle detalle : detalles) {
                String producto = detalle.getProducto() != null ? valor(detalle.getProducto().getNombre(), "Producto") : "Producto";
                int cantidad = detalle.getCantidad() != null ? detalle.getCantidad() : 0;
                double precio = detalle.getPrecioUnitario() != null ? detalle.getPrecioUnitario() : 0;
                double subtotal = detalle.getSubtotal() != null ? detalle.getSubtotal() : precio * cantidad;
                subtotalGeneral += subtotal;

                table.addCell(body(String.valueOf(item++), TextAlignment.CENTER));
                table.addCell(body(producto, TextAlignment.LEFT));
                table.addCell(body(String.valueOf(cantidad), TextAlignment.CENTER));
                table.addCell(body(moneda(precio), TextAlignment.RIGHT));
                table.addCell(body(moneda(subtotal), TextAlignment.RIGHT));
            }
        } else if (venta.getProducto() != null) {
            int cantidad = venta.getCantidad() != null ? venta.getCantidad() : 0;
            double precio = venta.getPrecioVenta() != null ? venta.getPrecioVenta() : 0;
            subtotalGeneral = precio * cantidad;
            table.addCell(body(String.valueOf(item), TextAlignment.CENTER));
            table.addCell(body(valor(venta.getProducto().getNombre(), "Producto"), TextAlignment.LEFT));
            table.addCell(body(String.valueOf(cantidad), TextAlignment.CENTER));
            table.addCell(body(moneda(precio), TextAlignment.RIGHT));
            table.addCell(body(moneda(subtotalGeneral), TextAlignment.RIGHT));
        }

        document.add(table);
        return subtotalGeneral;
    }

    private void agregarTotales(Document document, Venta venta, double subtotalGeneral) {
        Table totals = new Table(UnitValue.createPercentArray(new float[]{62, 18, 20}));
        totals.setWidth(UnitValue.createPercentValue(100));
        totals.setMarginBottom(20);

        String formaPago = valor(venta.getFormaPago(), "CONTADO");
        double total = venta.getTotal() != null ? venta.getTotal() : subtotalGeneral;

        totals.addCell(noteBox("Documento generado para visualizacion. No requiere descarga para ser consultado."));
        totals.addCell(totalLabel("Subtotal"));
        totals.addCell(totalValue(moneda(subtotalGeneral), false));
        if (venta.getDescuento() != null && venta.getDescuento() > 0) {
            totals.addCell(blank());
            totals.addCell(totalLabel("Descuento"));
            totals.addCell(totalValue("- " + moneda(venta.getDescuento()), false).setFontColor(ColorConstants.RED));
        }
        totals.addCell(blank());
        totals.addCell(totalLabel("Forma de pago"));
        totals.addCell(totalValue(formaPago, false));
        if (venta.getMetodoPago() != null && !venta.getMetodoPago().isBlank()) {
            totals.addCell(blank());
            totals.addCell(totalLabel("Metodo de pago"));
            totals.addCell(totalValue(venta.getMetodoPago(), false));
            for (VentaPago pago : venta.getPagos()) {
                totals.addCell(blank()); totals.addCell(totalLabel(pago.getMetodo()));
                totals.addCell(totalValue(moneda(pago.getMonto().doubleValue()), false));
            }
            if (venta.getVuelto() != null && venta.getVuelto() > 0) {
                totals.addCell(blank()); totals.addCell(totalLabel("Vuelto"));
                totals.addCell(totalValue(moneda(venta.getVuelto()), false));
            }
        }
        totals.addCell(blank());
        totals.addCell(totalLabel("TOTAL"));
        totals.addCell(totalValue(moneda(total), true));

        if ("CREDITO".equals(formaPago) && venta.getDeuda() != null && venta.getDeuda() > 0) {
            totals.addCell(blank());
            totals.addCell(totalLabel("Saldo pendiente"));
            totals.addCell(totalValue(moneda(venta.getDeuda()), false).setFontColor(ColorConstants.RED));
        }
        document.add(totals);
        if (venta.getNota() != null && !venta.getNota().isBlank()) {
            document.add(new Paragraph("Nota de venta").setBold().setFontSize(10).setFontColor(VERDE));
            document.add(new Paragraph(venta.getNota()).setFontSize(9).setFontColor(GRIS_TEXTO).setMarginBottom(12));
        }
    }

    private void agregarPie(Document document) {
        Paragraph footer = new Paragraph("Gracias por su compra")
                .setTextAlignment(TextAlignment.CENTER)
                .setFontSize(10)
                .setFontColor(GRIS_TEXTO);
        document.add(footer);
    }

    private Path resolverLogo(LogoConfig logoConfig) {
        if (logoConfig == null || logoConfig.getRutaLogo() == null || logoConfig.getRutaLogo().isBlank()) {
            return null;
        }
        Path logoPath = Paths.get(logoDir).toAbsolutePath().normalize()
                .resolve(Paths.get(logoConfig.getRutaLogo()).getFileName().toString());
        return Files.exists(logoPath) ? logoPath : null;
    }

    private Cell label(String text) {
        return new Cell()
                .add(new Paragraph(text).setBold().setFontSize(8).setFontColor(GRIS_TEXTO))
                .setBackgroundColor(GRIS_FONDO)
                .setBorder(new SolidBorder(GRIS_LINEA, .6f))
                .setPadding(7);
    }

    private Cell value(String text) {
        return new Cell()
                .add(new Paragraph(text).setFontSize(9))
                .setBorder(new SolidBorder(GRIS_LINEA, .6f))
                .setPadding(7);
    }

    private Cell valueSpan(String text, int colspan) {
        return new Cell(1, colspan)
                .add(new Paragraph(text).setFontSize(9).setBold())
                .setBorder(new SolidBorder(GRIS_LINEA, .6f))
                .setPadding(7);
    }

    private Cell header(String text) {
        return new Cell()
                .add(new Paragraph(text).setBold().setFontSize(9).setFontColor(ColorConstants.WHITE))
                .setBackgroundColor(VERDE)
                .setBorder(Border.NO_BORDER)
                .setPadding(7)
                .setTextAlignment(TextAlignment.CENTER);
    }

    private Cell body(String text, TextAlignment alignment) {
        return new Cell()
                .add(new Paragraph(text).setFontSize(9))
                .setBorder(new SolidBorder(GRIS_LINEA, .5f))
                .setPadding(7)
                .setTextAlignment(alignment);
    }

    private Cell totalLabel(String text) {
        return new Cell()
                .add(new Paragraph(text).setBold().setFontSize(9).setTextAlignment(TextAlignment.RIGHT))
                .setBorder(Border.NO_BORDER)
                .setPadding(6);
    }

    private Cell totalValue(String text, boolean destacado) {
        Cell cell = new Cell()
                .add(new Paragraph(text).setBold().setFontSize(destacado ? 12 : 9))
                .setTextAlignment(TextAlignment.RIGHT)
                .setBorder(destacado ? new SolidBorder(VERDE, 1f) : Border.NO_BORDER)
                .setPadding(6);
        if (destacado) {
            cell.setBackgroundColor(VERDE_CLARO).setFontColor(VERDE);
        }
        return cell;
    }

    private Cell noteBox(String text) {
        return new Cell()
                .add(new Paragraph(text).setFontSize(8).setFontColor(GRIS_TEXTO))
                .setBorder(Border.NO_BORDER)
                .setPadding(6);
    }

    private Cell blank() {
        return new Cell().setBorder(Border.NO_BORDER);
    }

    private String valor(String value, String fallback) {
        return value != null && !value.isBlank() ? value : fallback;
    }

    private String moneda(double value) {
        return String.format("S/ %.2f", value);
    }
}
