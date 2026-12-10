package com.example.acceso.service;
import com.example.acceso.model.*;
import com.example.acceso.repository.EventoAuditoriaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.*;
@Service
public class AuditoriaService {
 public static final String ACTIVIDAD_CONFIRMADA = AuditoriaService.class.getName()+".actividadConfirmada";
 private final EventoAuditoriaRepository eventos;
 @org.springframework.beans.factory.annotation.Autowired private org.springframework.jdbc.core.JdbcTemplate jdbc;
 public AuditoriaService(EventoAuditoriaRepository eventos){this.eventos=eventos;}
 @Transactional public void registrar(Usuario usuario,String accion,String recurso,String anterior,String posterior) {
  EventoAuditoria e=new EventoAuditoria();
  if(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes r) {
   // El contenedor resuelve la direccion remota; no confiar en cabeceras enviadas por el cliente.
   e.setIp(r.getRequest().getRemoteAddr());
  }
  if(usuario!=null){e.setUsuarioId(usuario.getId());e.setUsuario(usuario.getUsuario());}
  e.setAccion(accion);e.setRecurso(recurso);e.setAnterior(anterior);e.setPosterior(posterior);eventos.save(e);
  if(accion!=null && !accion.startsWith("Solicitud HTTP") && !accion.startsWith("SOLICITUD_")
     && RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
   var request=attrs.getRequest();
   if(org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
    org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
      new org.springframework.transaction.support.TransactionSynchronization() {
       @Override public void afterCommit(){request.setAttribute(ACTIVIDAD_CONFIRMADA,Boolean.TRUE);}
      });
   } else request.setAttribute(ACTIVIDAD_CONFIRMADA,Boolean.TRUE);
  }
 }
 public String anterior(String tipo, Long id) {
  if(id==null || jdbc==null)return null;
  String consulta=switch(tipo) {
   case "cliente" -> "select nombre, documento, celular, correo, direccion, estado from clientes where id = ? for update";
   case "categoria" -> "select nombre, activo, estado from categorias where id = ? for update";
   case "proveedor" -> "select razon_social as nombre, documento, telefono, correo, direccion, activo, estado from proveedores where id = ? for update";
   case "ubicacion" -> "select nombre, codigo, direccion, telefono, tipo, activo from ubicacion_inventario where id = ? for update";
   default -> throw new IllegalArgumentException("Recurso no permitido");
  };
  var filas=jdbc.queryForList(consulta,id);
  if(filas.isEmpty())return null;
  var datos=new java.util.LinkedHashMap<String,Object>();
  filas.getFirst().forEach((campo,valor)->datos.put(campo.toLowerCase(java.util.Locale.ROOT),valor));
  return com.example.acceso.util.ActividadPresentacion.serializar(datos);
 }
 public static String datos(Object... pares) {
  var mapa=new java.util.LinkedHashMap<String,Object>();
  for(int i=0;i<pares.length;i+=2)mapa.put(pares[i].toString(),pares[i+1]);
  return com.example.acceso.util.ActividadPresentacion.serializar(mapa);
 }
 public Usuario actual() {
  if(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes r) {
   var s=r.getRequest().getSession(false);
   if(s!=null && s.getAttribute("usuarioLogeado") instanceof Usuario u)return u;
  } return null;
 }
}
