package com.example.acceso.controller;

import com.example.acceso.model.Permiso;
import com.example.acceso.model.Usuario;
import com.example.acceso.service.LoginAttemptService;
import com.example.acceso.service.PermisoService;
import com.example.acceso.service.SegundoFactorService;
import com.example.acceso.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class LoginController {
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.example.acceso.service.AuditoriaService auditoria;

    private static final Logger logger = LoggerFactory.getLogger(LoginController.class);

    private final UsuarioService usuarioService;
    private final PermisoService permisoService;
    private final LoginAttemptService loginAttemptService;
    private final SegundoFactorService segundoFactorService;

    @Value("${app.security.two-factor-enabled:true}")
    private boolean segundoFactorHabilitado;

    public LoginController(UsuarioService usuarioService,
                           PermisoService permisoService,
                           LoginAttemptService loginAttemptService,
                           SegundoFactorService segundoFactorService) {
        this.usuarioService = usuarioService;
        this.permisoService = permisoService;
        this.loginAttemptService = loginAttemptService;
        this.segundoFactorService = segundoFactorService;
    }

    @GetMapping("/login")
    public String login(@RequestParam(required = false) String redirect, Model model) {
        model.addAttribute("redirect", redirect);
        return "login";
    }

    @PostMapping("/login")
    public String loginPost(@RequestParam String usuario,
                            @RequestParam String clave,
                            @RequestParam(required = false) String redirect,
                            HttpServletRequest request,
                            HttpSession session,
                            Model model) {
        model.addAttribute("redirect", redirect);
        String ip = obtenerIpCliente(request);
        if (loginAttemptService.estaBloqueado(usuario, ip)) {
            long minutos = loginAttemptService.minutosRestantes(usuario, ip);
            model.addAttribute("error", "Demasiados intentos fallidos. Intenta nuevamente en " + minutos + " minutos.");
            return "login";
        }

        try {
            logger.info("Intento de login con usuario: {}", usuario);
            Usuario user = usuarioService.login(usuario, clave);

            if (user != null) {
                logger.info("Usuario {} encontrado en la base de datos", usuario);
                if (user.getPerfil() == null) {
                    logger.warn("El usuario {} no tiene un perfil asignado", usuario);
                    model.addAttribute("error", "Usuario sin perfil asignado. Contacta al administrador.");
                    return "login";
                }

                if (Boolean.TRUE.equals(user.getDebeCambiarClave())) {
                    session.setAttribute("usuarioCambioClaveId", user.getId());
                    session.setAttribute("usuarioCambioClaveLogin", usuario);
                    session.setAttribute("usuarioCambioClaveIp", ip);
                    session.setAttribute("redirectCambioClave", redirect);
                    return "redirect:/login/cambiar-clave";
                }

                session.setAttribute("usuarioPendiente2faId", user.getId());
                session.setAttribute("usuarioPendiente2faLogin", usuario);
                session.setAttribute("usuarioPendiente2faIp", ip);
                session.setAttribute("redirectPendiente2fa", redirect);
                segundoFactorService.limpiar(session.getId());
                if (!segundoFactorHabilitado) {
                    return completarLogin(user, session);
                }
                return "redirect:/login/verificar";
            }

            logger.warn("Credenciales incorrectas para usuario: {}", usuario);
            if (loginAttemptService.registrarFallo(usuario, ip)) {
                model.addAttribute("error", "Superaste los 5 intentos fallidos. Tu acceso queda restringido por 15 minutos.");
            } else {
                int restantes = loginAttemptService.intentosRestantes(usuario, ip);
                model.addAttribute("error", "Credenciales incorrectas. Te quedan " + restantes + " intento(s) antes del bloqueo.");
            }
            return "login";
        } catch (RuntimeException e) {
            if ("USUARIO_DESACTIVADO".equals(e.getMessage())) {
                logger.warn("Intento de login de usuario desactivado: {}", usuario);
                model.addAttribute("error", "Usuario desactivado. Contacte al administrador.");
            } else {
                if (loginAttemptService.registrarFallo(usuario, ip)) {
                    model.addAttribute("error", "Superaste los 5 intentos fallidos. Tu acceso queda restringido por 15 minutos.");
                } else {
                    model.addAttribute("error", "Error al iniciar sesion: " + e.getMessage());
                }
            }
            return "login";
        } catch (Exception e) {
            logger.error("ERROR DURANTE LOGIN con usuario {}: ", usuario, e);
            if (loginAttemptService.registrarFallo(usuario, ip)) {
                model.addAttribute("error", "Superaste los 5 intentos fallidos. Tu acceso queda restringido por 15 minutos.");
            } else {
                model.addAttribute("error", "Error al iniciar sesion: " + e.getMessage());
            }
            return "login";
        }
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        segundoFactorService.limpiar(session.getId());
        if(auditoria!=null && session.getAttribute("usuarioLogeado") instanceof Usuario u) auditoria.registrar(u,"Sesion cerrada","usuario/"+u.getId(),null,"Cierre de sesion");
        session.invalidate();
        return "redirect:/login";
    }

    @GetMapping("/login/olvide")
    public String olvideClave() {
        return "login-olvide";
    }

    @PostMapping("/login/olvide")
    public String enviarClaveTemporal(@RequestParam String identificador, Model model) {
        try {
            usuarioService.solicitarRecuperacionClave(identificador);
            model.addAttribute("success", "Si la cuenta existe y tiene correo registrado, enviaremos una contrasena temporal.");
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
        }
        return "login-olvide";
    }

    @GetMapping("/login/cambiar-clave")
    public String cambiarClaveTemporal(HttpSession session, Model model) {
        Usuario usuario = obtenerUsuarioCambioClave(session);
        if (usuario == null) {
            return "redirect:/login";
        }
        model.addAttribute("nombreUsuario", usuario.getNombre());
        return "login-cambiar-clave";
    }

    @PostMapping("/login/cambiar-clave")
    public String guardarClaveTemporal(@RequestParam String nuevaClave,
                                       @RequestParam String confirmarClave,
                                       HttpSession session,
                                       Model model) {
        Usuario usuario = obtenerUsuarioCambioClave(session);
        if (usuario == null) {
            return "redirect:/login";
        }

        try {
            usuarioService.cambiarClaveTemporal(usuario.getId(), nuevaClave, confirmarClave);
            session.setAttribute("usuarioPendiente2faId", usuario.getId());
            session.setAttribute("usuarioPendiente2faLogin", session.getAttribute("usuarioCambioClaveLogin"));
            session.setAttribute("usuarioPendiente2faIp", session.getAttribute("usuarioCambioClaveIp"));
            session.setAttribute("redirectPendiente2fa", session.getAttribute("redirectCambioClave"));
            session.removeAttribute("usuarioCambioClaveId");
            session.removeAttribute("usuarioCambioClaveLogin");
            session.removeAttribute("usuarioCambioClaveIp");
            session.removeAttribute("redirectCambioClave");
            segundoFactorService.limpiar(session.getId());
            if (!segundoFactorHabilitado) {
                return completarLogin(usuario, session);
            }
            return "redirect:/login/verificar";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("nombreUsuario", usuario.getNombre());
            return "login-cambiar-clave";
        }
    }

    @GetMapping("/login/verificar")
    public String verificarLogin(HttpSession session, Model model) {
        Usuario usuario = obtenerUsuarioPendiente(session);
        if (usuario == null) {
            return "redirect:/login";
        }
        prepararModeloVerificacion(model, usuario, session, false);
        return "login-verificar";
    }

    @PostMapping("/login/verificar/enviar")
    public String enviarCodigo(@RequestParam String canal,
                               HttpSession session,
                               Model model) {
        Usuario usuario = obtenerUsuarioPendiente(session);
        if (usuario == null) {
            return "redirect:/login";
        }
        try {
            SegundoFactorService.ResultadoEnvio resultado = segundoFactorService.enviarCodigo(session.getId(), usuario, canal);
            model.addAttribute("mensaje", resultado.mensaje());
            model.addAttribute("whatsappUrl", resultado.whatsappUrl());
            model.addAttribute("codigoEnviado", true);
            model.addAttribute("canalSeleccionado", canal);
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
        }
        prepararModeloVerificacion(model, usuario, session, true);
        return "login-verificar";
    }

    @PostMapping("/login/verificar")
    public String confirmarCodigo(@RequestParam String codigo,
                                  HttpSession session,
                                  Model model) {
        Usuario usuario = obtenerUsuarioPendiente(session);
        if (usuario == null) {
            return "redirect:/login";
        }

        if (!segundoFactorService.verificarCodigo(session.getId(), usuario.getId(), codigo)) {
            model.addAttribute("error", "Codigo incorrecto o vencido. Solicita uno nuevo e intenta otra vez.");
            prepararModeloVerificacion(model, usuario, session, true);
            return "login-verificar";
        }

        return completarLogin(usuario, session);
    }

    @PostMapping("/login/cancelar")
    public String cancelarLogin(HttpSession session) {
        segundoFactorService.limpiar(session.getId());
        session.invalidate();
        return "redirect:/login";
    }

    private String obtenerIpCliente(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private Usuario obtenerUsuarioPendiente(HttpSession session) {
        Object usuarioId = session.getAttribute("usuarioPendiente2faId");
        if (!(usuarioId instanceof Long id)) {
            return null;
        }
        return usuarioService.buscarPorId(id);
    }

    private Usuario obtenerUsuarioCambioClave(HttpSession session) {
        Object usuarioId = session.getAttribute("usuarioCambioClaveId");
        if (!(usuarioId instanceof Long id)) {
            return null;
        }
        Usuario usuario = usuarioService.buscarPorId(id);
        if (usuario == null || !Boolean.TRUE.equals(usuario.getDebeCambiarClave())) {
            return null;
        }
        return usuario;
    }

    private void prepararModeloVerificacion(Model model, Usuario usuario, HttpSession session, boolean mostrarCodigo) {
        model.addAttribute("nombreUsuario", usuario.getNombre());
        model.addAttribute("tieneCorreo", segundoFactorService.tieneCorreo(usuario));
        model.addAttribute("correoEnmascarado", segundoFactorService.enmascararCorreo(usuario.getCorreo()));
        model.addAttribute("tieneCelular", segundoFactorService.tieneCelular(usuario));
        model.addAttribute("celularEnmascarado", segundoFactorService.enmascararCelular(usuario.getCelular()));
        model.addAttribute("mostrarCodigo", mostrarCodigo);
        model.addAttribute("redirect", session.getAttribute("redirectPendiente2fa"));
    }

    private String completarLogin(Usuario usuario, HttpSession session) {
        if (org.springframework.web.context.request.RequestContextHolder.getRequestAttributes() instanceof org.springframework.web.context.request.ServletRequestAttributes attrs)
            attrs.getRequest().changeSessionId();
        session.setAttribute("usuarioLogeado", usuario);
        List<Permiso> misPermisos = permisoService.listarPorPerfil(usuario.getPerfil());
        session.setAttribute("misPermisos", misPermisos);
        if(auditoria!=null) auditoria.registrar(usuario,"Sesion iniciada","usuario/"+usuario.getId(),null,"Autenticacion completada");

        String login = (String) session.getAttribute("usuarioPendiente2faLogin");
        String ip = (String) session.getAttribute("usuarioPendiente2faIp");
        if (login != null && ip != null) {
            loginAttemptService.registrarExito(login, ip);
        }

        Object redirectObj = session.getAttribute("redirectPendiente2fa");
        session.removeAttribute("usuarioPendiente2faId");
        session.removeAttribute("usuarioPendiente2faLogin");
        session.removeAttribute("usuarioPendiente2faIp");
        session.removeAttribute("redirectPendiente2fa");

        String redirect = redirectObj instanceof String valor ? valor : null;
        logger.info("Login exitoso{} para usuario: {} con perfil: {}",
                segundoFactorHabilitado ? " con doble verificacion" : "",
                usuario.getUsuario(), usuario.getPerfil().getNombre());
        if (Boolean.TRUE.equals(usuario.getCuentaSucursal())) return "redirect:/ventas/nueva";
        if (redirect != null && redirect.startsWith("/") && !redirect.startsWith("//")) {
            return "redirect:" + redirect;
        }
        return Boolean.TRUE.equals(usuario.getEsSuperAdmin()) ? "redirect:/" : "redirect:/catalogo";
    }
}
