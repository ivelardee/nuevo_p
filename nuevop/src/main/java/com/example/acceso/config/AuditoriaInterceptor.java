package com.example.acceso.config;
import com.example.acceso.model.Usuario;
import com.example.acceso.service.AuditoriaService;
import jakarta.servlet.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
@Component
public class AuditoriaInterceptor implements HandlerInterceptor {
 private final AuditoriaService auditoria;
 public AuditoriaInterceptor(AuditoriaService auditoria){this.auditoria=auditoria;}
 @Override public void afterCompletion(HttpServletRequest r,HttpServletResponse response,Object handler,Exception ex) {
  if(java.util.Set.of("GET","HEAD","OPTIONS").contains(r.getMethod()))return;
  var s=r.getSession(false);
  if(s==null || !(s.getAttribute("usuarioLogeado") instanceof Usuario u))return;
  if(ex==null && response.getStatus()<400 && Boolean.TRUE.equals(r.getAttribute(AuditoriaService.ACTIVIDAD_CONFIRMADA)))return;
  String ruta=r.getRequestURI();
  // Solo metadatos: nunca cuerpos, claves, tokens o parametros de consulta.
  try{auditoria.registrar(u,(ex!=null || response.getStatus()>=400 ? "Solicitud HTTP fallida: " : "Solicitud HTTP: ")+r.getMethod(),ruta,null,"HTTP "+response.getStatus()+(ex==null?"":" ERROR"));}
  catch(RuntimeException error){org.slf4j.LoggerFactory.getLogger(getClass()).error("No se pudo registrar auditoria de {}",ruta);}
 }
}
