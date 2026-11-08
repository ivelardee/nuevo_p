package com.example.acceso.config;
import com.example.acceso.model.Usuario;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
@Component
public class OperacionSecurityInterceptor implements HandlerInterceptor {
 private final boolean activo;
 public OperacionSecurityInterceptor(@Value("${app.security.enforce:true}") boolean activo){this.activo=activo;}
 public static String token(HttpSession s){synchronized(s){if(s.getAttribute("appCsrf")==null)s.setAttribute("appCsrf",UUID.randomUUID().toString());return s.getAttribute("appCsrf").toString();}}
 private boolean publico(String p){return p.equals("/") || p.equals("/inicio") || p.equals("/catalogo") || p.startsWith("/catalogo/") || p.equals("/registro-cliente") || p.equals("/login") || p.startsWith("/login/") || p.equals("/error") || p.startsWith("/media/inicio/") || p.startsWith("/css/") || p.startsWith("/js/") || p.startsWith("/imagenes/") || p.startsWith("/webjars/") || p.startsWith("/vendor/");}
 @Override public boolean preHandle(HttpServletRequest r,HttpServletResponse response,Object handler)throws Exception {
  response.setHeader("X-Content-Type-Options","nosniff");response.setHeader("X-Frame-Options","SAMEORIGIN");response.setHeader("Referrer-Policy","strict-origin-when-cross-origin");
  if(!activo)return true;
  String p=r.getRequestURI().substring(r.getContextPath().length());
  HttpSession s=r.getSession(false);
  if(!publico(p) && (s==null || !(s.getAttribute("usuarioLogeado") instanceof Usuario))){
   String accept=r.getHeader("Accept");
   if("GET".equals(r.getMethod()) && accept!=null && accept.contains("text/html")) response.sendRedirect(r.getContextPath()+"/login");
   else response.sendError(401,"Inicia sesion para continuar");
   return false;
  }
  if(!Set.of("GET","HEAD","OPTIONS").contains(r.getMethod())) {
   String recibido=r.getHeader("X-CSRF-TOKEN");if(recibido==null)recibido=r.getParameter("_csrf");
   String esperado=s==null?null:(String)s.getAttribute("appCsrf");
   if(esperado==null || recibido==null || !MessageDigest.isEqual(esperado.getBytes(StandardCharsets.UTF_8),recibido.getBytes(StandardCharsets.UTF_8))){response.sendError(403,"Recarga la pagina antes de continuar");return false;}
  }
  return true;
 }
}
