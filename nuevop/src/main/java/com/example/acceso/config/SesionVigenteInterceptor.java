package com.example.acceso.config;

import com.example.acceso.model.Usuario;
import com.example.acceso.repository.UsuarioRepository;
import com.example.acceso.repository.PermisoRepository;
import jakarta.servlet.http.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/** Valida la cuenta y renueva autorizaciones antes de evaluar permisos o sedes. */
@Component
public class SesionVigenteInterceptor implements HandlerInterceptor {
    private final UsuarioRepository usuarios;
    private final PermisoRepository permisos;
    public SesionVigenteInterceptor(UsuarioRepository usuarios, PermisoRepository permisos){this.usuarios=usuarios;this.permisos=permisos;}
    @Override @Transactional
    public boolean preHandle(HttpServletRequest request,HttpServletResponse response,Object handler)throws Exception {
        if(!(handler instanceof HandlerMethod))return true;
        HttpSession session=request.getSession(false);
        if(session==null || !(session.getAttribute("usuarioLogeado") instanceof Usuario anterior))return true;
        Usuario actual=anterior.getId()==null?null:usuarios.findById(anterior.getId()).orElse(null);
        if(actual==null || !Boolean.TRUE.equals(actual.getActivo()) || Integer.valueOf(2).equals(actual.getEstado())
                || actual.getPerfil()==null || !Boolean.TRUE.equals(actual.getPerfil().getActivo()) || Integer.valueOf(2).equals(actual.getPerfil().getEstado())) {
            session.invalidate();
            if("GET".equals(request.getMethod()) && request.getHeader("Accept")!=null && request.getHeader("Accept").contains("text/html"))response.sendRedirect(request.getContextPath()+"/login");
            else response.sendError(401,"La sesion ya no esta autorizada. Inicia sesion nuevamente.");
            return false;
        }
        session.setAttribute("usuarioLogeado",actual);
        session.setAttribute("misPermisos",permisos.findByPerfil(actual.getPerfil()));
        return true;
    }
}
