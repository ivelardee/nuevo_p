package com.example.acceso.service;

import com.example.acceso.model.Cliente;
import com.example.acceso.model.Cuota;
import com.example.acceso.model.Venta;
import com.example.acceso.repository.CuotaRepository;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class CobranzaService {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private final CuotaRepository cuotaRepository;
    private final ClienteService clienteService;
    private final CorreoService correoService;

    public CobranzaService(CuotaRepository cuotaRepository, ClienteService clienteService, CorreoService correoService) {
        this.cuotaRepository = cuotaRepository;
        this.clienteService = clienteService;
        this.correoService = correoService;
    }

    public ResumenCobranza obtenerResumen(int diasAnticipacion) {
        if (diasAnticipacion < 0 || diasAnticipacion > 365) {
            throw new IllegalArgumentException("El rango de alertas debe estar entre 0 y 365 dias.");
        }
        LocalDate hoy = LocalDate.now();
        List<AlertaCobranza> alertas = cuotaRepository
                .findByEstadoAndFechaVencimientoLessThanEqualOrderByFechaVencimientoAsc(
                        "PENDIENTE", hoy.plusDays(diasAnticipacion))
                .stream()
                .filter(cuota -> cuota.getFechaVencimiento() != null)
                .map(cuota -> crearAlerta(cuota, hoy))
                .toList();
        long vencidas = alertas.stream().filter(AlertaCobranza::isVencida).count();
        double montoPendiente = alertas.stream().mapToDouble(AlertaCobranza::getMonto).sum();
        return new ResumenCobranza(alertas, vencidas, alertas.size() - vencidas, montoPendiente);
    }

    public void enviarCorreoCobranza(Long cuotaId) throws Exception {
        Cuota cuota = obtenerCuotaPendiente(cuotaId);
        AlertaCobranza alerta = crearAlerta(cuota, LocalDate.now());
        if (alerta.getCorreo() == null) {
            throw new IllegalArgumentException("El cliente no tiene un correo registrado.");
        }
        correoService.enviarTexto(alerta.getCorreo(), "Recordatorio de pago - Natural Time", alerta.getMensaje());
    }

    public AlertaCobranza registrarContacto(Long cuotaId, String canal, String valor) {
        Cuota cuota = obtenerCuotaPendiente(cuotaId);
        Venta venta = cuota.getVentaCredito() != null ? cuota.getVentaCredito().getVenta() : null;
        if (venta == null || venta.getDocumentoCliente() == null || venta.getDocumentoCliente().isBlank()) {
            throw new IllegalArgumentException("La venta no tiene un documento de cliente asociado.");
        }

        Cliente cliente = clienteService.buscarPorDocumento(venta.getDocumentoCliente());
        if (cliente == null) {
            cliente = new Cliente();
            cliente.setDocumento(venta.getDocumentoCliente().trim());
            cliente.setNombre(primerTexto(venta.getNombreCliente(), "Cliente"));
        }

        String contacto = textoOpcional(valor);
        if ("correo".equalsIgnoreCase(canal)) {
            cliente.setCorreo(validarCorreo(contacto));
        } else if ("whatsapp".equalsIgnoreCase(canal)) {
            cliente.setCelular(validarCelular(contacto));
        } else {
            throw new IllegalArgumentException("Canal de contacto invalido.");
        }
        clienteService.guardar(cliente);
        return crearAlerta(cuota, LocalDate.now());
    }

    private AlertaCobranza crearAlerta(Cuota cuota, LocalDate hoy) {
        Venta venta = cuota.getVentaCredito() != null ? cuota.getVentaCredito().getVenta() : null;
        String documentoCliente = venta != null ? venta.getDocumentoCliente() : null;
        Cliente cliente = documentoCliente != null ? clienteService.buscarPorDocumento(documentoCliente) : null;
        String nombre = primerTexto(cliente != null ? cliente.getNombre() : null,
                venta != null ? venta.getNombreCliente() : null, "Cliente");
        String correo = correoValidoOpcional(cliente != null ? cliente.getCorreo() : null);
        String celular = celularValidoOpcional(cliente != null ? cliente.getCelular() : null);
        long dias = ChronoUnit.DAYS.between(hoy, cuota.getFechaVencimiento());
        double monto = cuota.getMonto() != null ? cuota.getMonto() : 0;
        String comprobante = primerTexto(venta != null ? venta.getNumeroDocumento() : null, "venta a credito");
        String situacion = dias < 0
                ? "vencio el " + FECHA.format(cuota.getFechaVencimiento())
                : "vence el " + FECHA.format(cuota.getFechaVencimiento());
        String mensaje = String.format(
                "Hola %s, le recordamos que la cuota N. %d de %s, por S/ %.2f, %s. "
                        + "Agradecemos realizar el pago. Natural Time.",
                nombre, cuota.getNumeroCuota(), comprobante, monto, situacion);
        return new AlertaCobranza(cuota.getId(), cuota.getNumeroCuota(), cuota.getFechaVencimiento(),
                monto, dias, nombre, documentoCliente, correo, celular, crearWhatsappUrl(celular, mensaje), mensaje);
    }

    private String crearWhatsappUrl(String celular, String mensaje) {
        String numero = celularValidoOpcional(celular);
        if (numero == null) return null;
        return "https://wa.me/51" + numero + "?text=" + URLEncoder.encode(mensaje, StandardCharsets.UTF_8);
    }

    private Cuota obtenerCuotaPendiente(Long cuotaId) {
        if (cuotaId == null || cuotaId <= 0) {
            throw new IllegalArgumentException("La cuota indicada no es valida.");
        }
        Cuota cuota = cuotaRepository.findById(cuotaId)
                .orElseThrow(() -> new IllegalArgumentException("La cuota no existe."));
        if (!"PENDIENTE".equalsIgnoreCase(cuota.getEstado())) {
            throw new IllegalArgumentException("La cuota ya no esta pendiente.");
        }
        if (cuota.getVentaCredito() == null || cuota.getVentaCredito().getVenta() == null) {
            throw new IllegalArgumentException("La cuota no tiene una venta asociada.");
        }
        if (cuota.getFechaVencimiento() == null) {
            throw new IllegalArgumentException("La cuota no tiene fecha de vencimiento.");
        }
        return cuota;
    }

    private String validarCorreo(String correo) {
        String normalizado = textoOpcional(correo);
        if (normalizado == null || normalizado.length() > 254 || !EMAIL.matcher(normalizado).matches()) {
            throw new IllegalArgumentException("Ingresa un correo valido.");
        }
        return normalizado.toLowerCase();
    }

    private String correoValidoOpcional(String correo) {
        try {
            return validarCorreo(correo);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String validarCelular(String celular) {
        String numero = celular == null ? "" : celular.replaceAll("\\D", "");
        if (numero.startsWith("51") && numero.length() == 11) numero = numero.substring(2);
        if (!numero.matches("9\\d{8}")) {
            throw new IllegalArgumentException("Ingresa un celular peruano valido de 9 digitos que empiece con 9.");
        }
        return numero;
    }

    private String celularValidoOpcional(String celular) {
        try {
            return validarCelular(celular);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String primerTexto(String... valores) {
        for (String valor : valores) if (valor != null && !valor.isBlank()) return valor.trim();
        return "";
    }

    private String textoOpcional(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    public static class ResumenCobranza {
        private final List<AlertaCobranza> alertas;
        private final long vencidas;
        private final long porVencer;
        private final double montoPendiente;

        public ResumenCobranza(List<AlertaCobranza> alertas, long vencidas, long porVencer, double montoPendiente) {
            this.alertas = alertas; this.vencidas = vencidas; this.porVencer = porVencer; this.montoPendiente = montoPendiente;
        }
        public List<AlertaCobranza> getAlertas() { return alertas; }
        public long getVencidas() { return vencidas; }
        public long getPorVencer() { return porVencer; }
        public double getMontoPendiente() { return montoPendiente; }
    }

    public static class AlertaCobranza {
        private final Long cuotaId;
        private final Integer numeroCuota;
        private final LocalDate fechaVencimiento;
        private final double monto;
        private final long diasRestantes;
        private final String clienteNombre;
        private final String clienteDocumento;
        private final String correo;
        private final String celular;
        private final String whatsappUrl;
        private final String mensaje;

        public AlertaCobranza(Long cuotaId, Integer numeroCuota, LocalDate fechaVencimiento, double monto,
                             long diasRestantes, String clienteNombre, String clienteDocumento, String correo,
                             String celular, String whatsappUrl, String mensaje) {
            this.cuotaId = cuotaId; this.numeroCuota = numeroCuota; this.fechaVencimiento = fechaVencimiento;
            this.monto = monto; this.diasRestantes = diasRestantes; this.clienteNombre = clienteNombre;
            this.clienteDocumento = clienteDocumento; this.correo = correo; this.celular = celular;
            this.whatsappUrl = whatsappUrl; this.mensaje = mensaje;
        }
        public boolean isVencida() { return diasRestantes < 0; }
        public Long getCuotaId() { return cuotaId; }
        public Integer getNumeroCuota() { return numeroCuota; }
        public LocalDate getFechaVencimiento() { return fechaVencimiento; }
        public double getMonto() { return monto; }
        public long getDiasRestantes() { return diasRestantes; }
        public String getClienteNombre() { return clienteNombre; }
        public String getClienteDocumento() { return clienteDocumento; }
        public String getCorreo() { return correo; }
        public String getCelular() { return celular; }
        public String getWhatsappUrl() { return whatsappUrl; }
        public String getMensaje() { return mensaje; }
    }
}
