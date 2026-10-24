package com.example.acceso.config;

import com.example.acceso.model.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class ClienteAccessInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return true;
        }
        Object usuarioObj = session.getAttribute("usuarioLogeado");
        if (!(usuarioObj instanceof Usuario usuario) || usuario.getCliente() == null) {
            return true;
        }

        String path = request.getRequestURI();
        if (path.equals("/") || path.equals("/inicio") || path.startsWith("/media/inicio/") || path.equals("/catalogo")
                || path.startsWith("/catalogo/")
                || path.equals("/checkout")
                || path.equals("/error")
                || path.equals("/mis-pedidos")
                || path.startsWith("/mis-pedidos/")
                || path.equals("/logout")
                || path.startsWith("/css/")
                || path.startsWith("/js/")
                || path.startsWith("/imagenes/")
                || path.startsWith("/pagos/")
                || path.startsWith("/webjars/")) {
            return true;
        }

        response.sendRedirect("/mis-pedidos");
        return false;
    }
}
