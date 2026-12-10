package com.example.acceso.config;
import com.example.acceso.model.*;
import com.example.acceso.repository.VentaRepository;
import jakarta.servlet.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import java.util.*;
import java.util.regex.*;
@Component
public class SucursalAccessInterceptor implements HandlerInterceptor {
 private final VentaRepository ventas;public SucursalAccessInterceptor(VentaRepository v){ventas=v;}
 @Override public boolean preHandle(HttpServletRequest r,HttpServletResponse response,Object handler)throws Exception {
  HttpSession s=r.getSession(false);if(s==null || !(s.getAttribute("usuarioLogeado") instanceof Usuario u) || !Boolean.TRUE.equals(u.getCuentaSucursal()))return true;
  String p=r.getRequestURI();if(p.equals("/")){response.sendRedirect("/ventas/nueva");return false;}
  if(p.startsWith("/css/")||p.startsWith("/js/")||p.startsWith("/webjars/")||p.startsWith("/imagenes/")||p.startsWith("/pagos/")||p.startsWith("/login")||p.equals("/logout")||p.equals("/error"))return true;
  Matcher venta=Pattern.compile("/ventas/(?:detalle|ticket|enviar-comprobante|api/cuotas|api/nota-credito)/(\\d+)").matcher(p);
  if(venta.matches()){
   Venta v=ventas.findById(Long.valueOf(venta.group(1))).orElse(null);
   if(v!=null && v.getCajaSesion()!=null && u.getUbicacionInventario()!=null && Objects.equals(u.getUbicacionInventario().getId(),v.getCajaSesion().getTienda().getId()))return true;
   response.sendError(403,"Venta de otra sede o no disponible");return false;
  }
  boolean lectura="GET".equals(r.getMethod());
  if(lectura && (Set.of("/ventas/nueva","/ventas/pago","/ventas/listar","/ventas/api/series-comprobante","/productos/api/listar","/ventas/reportes-tienda","/ventas/reportes-tienda/excel","/ventas/reportes-detalle").contains(p)||p.startsWith("/ventas/cliente/")||p.startsWith("/ventas/buscar-cliente/")||p.startsWith("/ventas/validar-stock/")))return true;
  if(p.equals("/ventas/caja")||p.startsWith("/ventas/caja/"))return true;
  if("POST".equals(r.getMethod()) && Set.of("/ventas/guardar","/promociones/validar-clave").contains(p))return true;
  response.sendError(403,"El acceso de sucursal solo permite operar su punto de venta");return false;
 }
}
