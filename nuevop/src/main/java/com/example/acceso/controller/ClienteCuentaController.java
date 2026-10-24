package com.example.acceso.controller;

import com.example.acceso.model.Cliente;
import com.example.acceso.model.Pedido;
import com.example.acceso.model.Perfil;
import com.example.acceso.model.Usuario;
import com.example.acceso.repository.ClienteRepository;
import com.example.acceso.repository.PerfilRepository;
import com.example.acceso.repository.UsuarioRepository;
import com.example.acceso.service.PdfService;
import com.example.acceso.service.PedidoService;
import com.example.acceso.service.VentaService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class ClienteCuentaController {
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final PedidoService pedidoService;
    private final PdfService pdfService;
    private final VentaService ventaService;

    public ClienteCuentaController(ClienteRepository clienteRepository,
                                   UsuarioRepository usuarioRepository,
                                   PerfilRepository perfilRepository,
                                   BCryptPasswordEncoder passwordEncoder,
                                   PedidoService pedidoService,
                                   PdfService pdfService,
                                   VentaService ventaService) {
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.perfilRepository = perfilRepository;
        this.passwordEncoder = passwordEncoder;
        this.pedidoService = pedidoService;
        this.pdfService = pdfService;
        this.ventaService = ventaService;
    }

    @GetMapping("/registro-cliente")
    public String registroCliente(Model model) {
        model.addAttribute("cliente", new Cliente());
        return "registro-cliente";
    }

    @PostMapping("/registro-cliente")
    public String guardarRegistro(@RequestParam String nombre,
                                  @RequestParam String documento,
                                  @RequestParam String correo,
                                  @RequestParam(required = false) String celular,
                                  @RequestParam(required = false) String direccion,
                                  @RequestParam String clave,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        try {
            String documentoLimpio = documento == null ? "" : documento.replaceAll("\\D", "");
            String correoLimpio = correo == null ? "" : correo.trim().toLowerCase();
            if (!documentoLimpio.matches("\\d{8}|\\d{11}")) {
                throw new IllegalArgumentException("Ingresa DNI de 8 digitos o RUC de 11 digitos.");
            }
            if (!correoLimpio.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                throw new IllegalArgumentException("Ingresa un correo valido.");
            }
            if (clave == null || clave.trim().length() < 4) {
                throw new IllegalArgumentException("La clave debe tener al menos 4 caracteres.");
            }
            if (usuarioRepository.findByUsuario(correoLimpio).isPresent() || usuarioRepository.findByCorreo(correoLimpio).isPresent()) {
                throw new IllegalArgumentException("Ya existe una cuenta con ese correo.");
            }

            Cliente cliente = clienteRepository.findByDocumento(documentoLimpio).orElseGet(Cliente::new);
            cliente.setNombre(normalizarTexto(nombre, "nombre"));
            cliente.setDocumento(documentoLimpio);
            cliente.setCorreo(correoLimpio);
            cliente.setCelular(normalizarCelularOpcional(celular));
            cliente.setDireccion(direccion == null || direccion.isBlank() ? null : direccion.trim());
            cliente.setEstado(1);
            cliente = clienteRepository.save(cliente);

            Perfil perfilCliente = perfilRepository.findByNombreIgnoreCase("Cliente")
                    .orElseGet(() -> {
                        Perfil perfil = new Perfil();
                        perfil.setNombre("Cliente");
                        perfil.setActivo(true);
                        perfil.setEsSuperAdmin(false);
                        return perfilRepository.save(perfil);
                    });

            Usuario usuario = new Usuario();
            usuario.setNombre(cliente.getNombre());
            usuario.setUsuario(correoLimpio);
            usuario.setCorreo(correoLimpio);
            usuario.setCelular(cliente.getCelular());
            usuario.setClave(passwordEncoder.encode(clave.trim()));
            usuario.setPerfil(perfilCliente);
            usuario.setCliente(cliente);
            usuario.setActivo(true);
            usuario.setEstado(1);
            usuarioRepository.save(usuario);

            redirectAttributes.addFlashAttribute("success", "Cuenta creada. Inicia sesion con tu correo.");
            return "redirect:/login";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("nombre", nombre);
            model.addAttribute("documento", documento);
            model.addAttribute("correo", correo);
            model.addAttribute("celular", celular);
            model.addAttribute("direccion", direccion);
            return "registro-cliente";
        }
    }

    @GetMapping("/mis-pedidos")
    public String misPedidos(HttpSession session, Model model) {
        Usuario usuario = (Usuario) session.getAttribute("usuarioLogeado");
        if (usuario == null) {
            return "redirect:/login?redirect=/mis-pedidos";
        }
        if (usuario.getCliente() == null) {
            return "redirect:/";
        }
        List<Pedido> pedidos = pedidoService.listarPorCliente(usuario.getCliente());
        model.addAttribute("pedidos", pedidos);
        return "mis-pedidos";
    }

    @PostMapping("/mis-pedidos/{id}/cancelar")
    public String cancelarPedido(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        Usuario usuario = (Usuario) session.getAttribute("usuarioLogeado");
        if (usuario == null) {
            return "redirect:/login?redirect=/mis-pedidos";
        }
        try {
            pedidoService.cancelarPorCliente(id, usuario);
            redirectAttributes.addFlashAttribute("success", "Pedido cancelado.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/mis-pedidos";
    }

    @GetMapping({"/mis-pedidos/{id}/nota-venta", "/mis-pedidos/{id}/boleta"})
    public ResponseEntity<byte[]> descargarBoleta(@PathVariable Long id, HttpSession session) throws Exception {
        Usuario usuario = (Usuario) session.getAttribute("usuarioLogeado");
        Pedido pedido = pedidoService.buscarPorId(id);
        if (usuario == null || usuario.getCliente() == null || pedido == null || pedido.getCliente() == null
                || !pedido.getCliente().getId().equals(usuario.getCliente().getId())) {
            return ResponseEntity.status(403).build();
        }
        if (pedido.getVenta() == null) {
            return ResponseEntity.notFound().build();
        }
        byte[] pdf = pdfService.generarFacturaVenta(pedido.getVenta(), ventaService.obtenerDetallesPorVenta(pedido.getVenta()));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=nota-venta-pedido-" + pedido.getId() + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    private String normalizarTexto(String valor, String campo) {
        String texto = valor == null ? "" : valor.trim().replaceAll("\\s+", " ");
        if (texto.length() < 3) {
            throw new IllegalArgumentException("Ingresa un " + campo + " valido.");
        }
        return texto;
    }

    private String normalizarCelularOpcional(String celular) {
        if (celular == null || celular.isBlank()) {
            return null;
        }
        String numero = celular.replaceAll("\\D", "");
        if (!numero.matches("9\\d{8}")) {
            throw new IllegalArgumentException("El celular debe tener 9 digitos y empezar con 9.");
        }
        return numero;
    }
}
