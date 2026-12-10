package com.example.acceso.service;

import com.example.acceso.model.Usuario;
import com.example.acceso.repository.UsuarioRepository;
import com.example.acceso.util.NombreValidator;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.SecureRandom;
import java.util.List;
import java.util.Optional;

@Service
public class UsuarioService {
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.example.acceso.service.AuditoriaService auditoria;

    private final UsuarioRepository usuarioRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final CorreoService correoService;
    private final SecureRandom secureRandom;
    private static final Logger logger = LoggerFactory.getLogger(UsuarioService.class);
    private static final String CARACTERES_CLAVE_TEMPORAL = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";

    public UsuarioService(UsuarioRepository usuarioRepository,
                          BCryptPasswordEncoder passwordEncoder,
                          CorreoService correoService,
                          SecureRandom secureRandom) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.correoService = correoService;
        this.secureRandom = secureRandom;
    }

    public Usuario login(String usuario, String clave) {
        logger.info("UsuarioService.login() - Buscando usuario: {}", usuario);
        Optional<Usuario> user = usuarioRepository.findByUsuario(usuario);

        if (user.isPresent()) {
            Usuario u = user.get();
            if (Boolean.TRUE.equals(u.getTrabajador())) return null;
            if (Integer.valueOf(2).equals(u.getEstado())) {
                return null;
            }
            
            // 🔥🔥🔥 AGREGAR ESTAS 3 LÍNEAS 🔥🔥🔥
            // En lugar de return null, podrías lanzar excepciones personalizadas
            if (u.getActivo() == null || !u.getActivo()) {
               throw new RuntimeException("USUARIO_DESACTIVADO");
            }
            
            logger.info("Usuario {} encontrado en BD. ID: {}", usuario, u.getId());

            if (u.getClave() != null) {

                if (passwordEncoder.matches(clave, u.getClave())) {
                    logger.info("Contraseña de {} coincide con BCrypt", usuario);
                    return u;
                }
                
                logger.warn("BCrypt NO coincide para usuario {}. Probando texto plano...", usuario);
                if (u.getClave().equals(clave)) {
                    logger.info("Contraseña de {} era texto plano. Hasheando ahora...", usuario);
                    u.setClave(passwordEncoder.encode(clave));
                    usuarioRepository.save(u);
                    return u;
                }
                
                logger.warn("Contraseña INCORRECTA para usuario {}", usuario);
            }
        } else {
            logger.warn("Usuario {} NO ENCONTRADO en BD", usuario);
        }
        return null;
    }

    public List<Usuario> listarUsuarios() {
        return usuarioRepository.findAll().stream().filter(u -> !Boolean.TRUE.equals(u.getTrabajador())).filter(u -> u.getEstado() == null || u.getEstado() != 2).toList();
    }

    public Usuario buscarPorId(Long id) {
        return usuarioRepository.findById(id).orElse(null);
    }

    @org.springframework.transaction.annotation.Transactional(rollbackFor = Exception.class)
    public void solicitarRecuperacionClave(String identificador) throws Exception {
        String valor = identificador == null ? "" : identificador.trim();
        if (valor.isBlank()) {
            return;
        }

        Optional<Usuario> usuarioOpt = valor.contains("@")
                ? usuarioRepository.findByCorreo(valor)
                : usuarioRepository.findByUsuario(valor);

        if (usuarioOpt.isEmpty()) {
            logger.warn("Solicitud de recuperacion para cuenta no encontrada: {}", valor);
            return;
        }

        Usuario usuario = usuarioOpt.get();
        if (usuario.getActivo() == null || !usuario.getActivo() || Integer.valueOf(2).equals(usuario.getEstado())) {
            logger.warn("Solicitud de recuperacion para usuario inactivo: {}", usuario.getUsuario());
            return;
        }
        if (usuario.getCorreo() == null || usuario.getCorreo().isBlank()) {
            throw new IllegalArgumentException("La cuenta no tiene un correo registrado. Contacta al administrador.");
        }

        String claveTemporal = generarClaveTemporal();
        usuario.setClave(passwordEncoder.encode(claveTemporal));
        usuario.setDebeCambiarClave(true);
        usuarioRepository.save(usuario);

        String mensaje = "Hola " + usuario.getNombre() + ",\n\n"
                + "Recibimos una solicitud para recuperar el acceso a tu cuenta.\n"
                + "Tu contrasena temporal es: " + claveTemporal + "\n\n"
                + "Ingresa al sistema con esta contrasena y se te pedira crear una nueva inmediatamente.\n"
                + "Si no solicitaste este cambio, contacta al administrador.";
        correoService.enviarTexto(usuario.getCorreo(), "Contrasena temporal - Natural Time", mensaje);
    }

    public void cambiarClaveTemporal(Long usuarioId, String nuevaClave, String confirmacionClave) {
        Usuario usuario = buscarPorId(usuarioId);
        if (usuario == null || !Boolean.TRUE.equals(usuario.getDebeCambiarClave())) {
            throw new IllegalArgumentException("No hay un cambio de contrasena pendiente.");
        }
        validarNuevaClave(nuevaClave, confirmacionClave);
        usuario.setClave(passwordEncoder.encode(nuevaClave.trim()));
        usuario.setDebeCambiarClave(false);
        usuarioRepository.save(usuario);
    }

    @org.springframework.transaction.annotation.Transactional
    public Usuario guardarUsuario(Usuario usuario) {
        boolean nuevo = usuario.getId() == null;
        Usuario existente = nuevo ? null : usuarioRepository.findById(usuario.getId()).orElseThrow(()->new IllegalArgumentException("Usuario no encontrado."));
        boolean protegido=existente!=null && Boolean.TRUE.equals(existente.getEsSuperAdmin());
        usuario.setEsSuperAdmin(protegido);
        if(nuevo && "admin".equalsIgnoreCase(usuario.getUsuario()))throw new IllegalArgumentException("El usuario admin esta reservado para el sistema.");
        if(protegido || usuario.getPerfil()!=null && Boolean.TRUE.equals(usuario.getPerfil().getEsSuperAdmin())) {
            Usuario actor=auditoria==null?null:auditoria.actual();
            if(!com.example.acceso.util.PermissionUtil.esAdministrador(actor))throw new IllegalArgumentException("Solo un administrador puede modificar cuentas o asignar perfiles protegidos.");
        }
        usuario.setNombre(NombreValidator.validarNombre(usuario.getNombre(), "nombre del usuario"));
        usuario.setUsuario(NombreValidator.validarUsuario(usuario.getUsuario()));
        usuario.setCelular(normalizarCelular(usuario.getCelular()));
        if (usuario.getClave() != null && !usuario.getClave().isEmpty()) {
            if (!usuario.getClave().startsWith("$2a$")) {
                usuario.setClave(passwordEncoder.encode(usuario.getClave()));
            }
            usuario.setDebeCambiarClave(false);
        } else if (usuario.getId() != null) {
            Usuario existingUser = usuarioRepository.findById(usuario.getId()).orElse(null);
            if (existingUser != null) {
                usuario.setClave(existingUser.getClave());
                usuario.setDebeCambiarClave(existingUser.getDebeCambiarClave());
            }
        }
        Usuario guardado = usuarioRepository.save(usuario);
        if (auditoria != null) auditoria.registrar(auditoria.actual(), nuevo ? "Usuario creado" : "Usuario modificado", "usuario/"+guardado.getId(), null, "Cuenta="+guardado.getUsuario()+" perfil="+(guardado.getPerfil()==null ? "Sin perfil" : guardado.getPerfil().getNombre())+" activo="+guardado.getActivo());
        return guardado;
    }

    @org.springframework.transaction.annotation.Transactional
    public void eliminarUsuario(Long id) {
        Usuario usuario = buscarPorId(id);
        if (usuario != null) {
            if (auditoria != null) auditoria.registrar(auditoria.actual(), "Usuario eliminado", "usuario/"+id, "activo="+usuario.getActivo(), "Cuenta="+usuario.getUsuario()+" activo=false");
            usuario.setEstado(2);
            usuario.setActivo(false);
            usuarioRepository.save(usuario);
        }
    }

    public long contarUsuarios() {
        return listarUsuarios().size();
    }

    private String normalizarCelular(String celular) {
        if (celular == null || celular.isBlank()) {
            return null;
        }
        String numero = celular.replaceAll("\\D", "");
        if (!numero.matches("9\\d{8}")) {
            throw new IllegalArgumentException("El celular debe tener 9 digitos y empezar con 9.");
        }
        return numero;
    }

    private String generarClaveTemporal() {
        StringBuilder clave = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            clave.append(CARACTERES_CLAVE_TEMPORAL.charAt(secureRandom.nextInt(CARACTERES_CLAVE_TEMPORAL.length())));
        }
        return clave.toString();
    }

    private void validarNuevaClave(String nuevaClave, String confirmacionClave) {
        String clave = nuevaClave == null ? "" : nuevaClave.trim();
        String confirmacion = confirmacionClave == null ? "" : confirmacionClave.trim();
        if (clave.length() < 6) {
            throw new IllegalArgumentException("La nueva contrasena debe tener al menos 6 caracteres.");
        }
        if (!clave.equals(confirmacion)) {
            throw new IllegalArgumentException("Las contrasenas no coinciden.");
        }
    }
}
