package com.example.acceso.service;
import com.example.acceso.model.*;
import com.example.acceso.repository.EventoAuditoriaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.*;
@Service
public class AuditoriaService {
 private final EventoAuditoriaRepository eventos;
 public AuditoriaService(EventoAuditoriaRepository eventos){this.eventos=eventos;}
 @Transactional public void registrar(Usuario usuario,String accion,String recurso,String anterior,String posterior) {
  EventoAuditoria e=new EventoAuditoria();
  if(usuario!=null){e.setUsuarioId(usuario.getId());e.setUsuario(usuario.getUsuario());}
  e.setAccion(accion);e.setRecurso(recurso);e.setAnterior(anterior);e.setPosterior(posterior);eventos.save(e);
 }
 public Usuario actual() {
  if(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes r) {
   var s=r.getRequest().getSession(false);
   if(s!=null && s.getAttribute("usuarioLogeado") instanceof Usuario u)return u;
  } return null;
 }
}
