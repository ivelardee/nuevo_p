package com.example.acceso.controller;
import com.example.acceso.model.*;
import com.example.acceso.repository.EventoAuditoriaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class ActividadControllerTest {
 private MockHttpSession admin(){var s=new MockHttpSession();var u=new Usuario();var p=new Perfil();p.setNombre("administrador");p.setEsSuperAdmin(true);u.setPerfil(p);s.setAttribute("usuarioLogeado",u);return s;}
 @Test void rechazaAnonimosYSinPermiso(){
  var repo=mock(EventoAuditoriaRepository.class);var c=new ActividadController(repo);
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->c.listar("","",null,null,0,new MockHttpSession(),new ExtendedModelMap()));
  var s=new MockHttpSession();s.setAttribute("usuarioLogeado",new Usuario());
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->c.listar("","",null,null,0,s,new ExtendedModelMap()));verifyNoInteractions(repo);
 }
 @Test void listaTodosConPaginacionYOrdenEstable(){
  var repo=mock(EventoAuditoriaRepository.class);when(repo.findAll(any(Specification.class),any(Pageable.class))).thenReturn(Page.empty());
  var m=new ExtendedModelMap();assertEquals("actividades",new ActividadController(repo).listar("","",null,null,-1,admin(),m));
  verify(repo).findAll(any(Specification.class),eq(PageRequest.of(0,25,Sort.by(Sort.Direction.DESC,"fecha","id"))));assertNotNull(m.get("eventos"));
 }
 @Test void rechazaRangoInvertidoSinConsultar(){
  var repo=mock(EventoAuditoriaRepository.class);var m=new ExtendedModelMap();
  new ActividadController(repo).listar("","",java.time.LocalDate.of(2026,11,8),java.time.LocalDate.of(2026,11,1),0,admin(),m);
  assertTrue(m.containsKey("errorFiltro"));verifyNoInteractions(repo);
 }
}
