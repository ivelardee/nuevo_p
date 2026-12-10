package com.example.acceso.service;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
@Service
public class CajaService {
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.example.acceso.service.AuditoriaService auditoria;
 private final CajaSesionRepository cajas;
 private final UsuarioRepository usuarios;
 private final UbicacionInventarioRepository tiendas;
 private final EntityManager em;
 public CajaService(CajaSesionRepository c, UsuarioRepository u, UbicacionInventarioRepository t, EntityManager e) { cajas=c; usuarios=u; tiendas=t; em=e; }
 public static boolean esStand(UbicacionInventario t) { return t != null && (Set.of("STAND-03","STAND-33","STAND-37").contains(t.getCodigo() == null ? "" : t.getCodigo()) || Set.of("STAND 3","STAND 33","STAND 37").contains(com.example.acceso.util.IdentidadUbicacion.nombre(t.getNombre()))); }
 public boolean permitida(Usuario u, UbicacionInventario t) {
  return com.example.acceso.util.PermissionUtil.esAdministrador(u)
    || (u.getUbicacionInventario()!=null && Objects.equals(u.getUbicacionInventario().getId(),t.getId()));
 }
 public List<UbicacionInventario> tiendas(Usuario u) {
  // Algunas cargas históricas contienen la misma sede con distinta capitalización.
  // Para caja debe mostrarse una sola sede, conservando la primera permitida.
  return tiendas.findAll().stream()
   .filter(t -> Boolean.TRUE.equals(t.getActivo()) && t.getTipo()==UbicacionInventario.Tipo.SUCURSAL && permitida(u,t))
   .collect(java.util.stream.Collectors.toMap(
    t -> t.getNombre() == null ? "" : t.getNombre().trim().toLowerCase(java.util.Locale.ROOT),
    t -> t, (primera, repetida) -> primera, java.util.LinkedHashMap::new))
   .values().stream().toList();
 }
 public List<Usuario> personal(Long tienda) { return usuarios.findAll().stream().filter(u -> TrabajadorService.esPersonal(u) && Boolean.TRUE.equals(u.getActivo()) && Integer.valueOf(1).equals(u.getEstado()) && u.getCliente()==null).toList(); }
 public List<CajaSesion> activas(Usuario u) { return cajas.findByOperadorIdAndAbiertaTrue(u.getId()); }
 @Transactional
 public CajaSesion abrir(Usuario u, Long tiendaId, Long cajeroId, String turno, BigDecimal monto) {
  UbicacionInventario t=em.find(UbicacionInventario.class,tiendaId,LockModeType.PESSIMISTIC_WRITE);
  if(t==null || !Boolean.TRUE.equals(t.getActivo()) || t.getTipo()!=UbicacionInventario.Tipo.SUCURSAL || !permitida(u,t)) throw new IllegalArgumentException("Tienda no permitida");
  if(!Set.of("AM","PM").contains(turno) || monto==null || monto.signum()<0 || monto.scale()>2 || monto.compareTo(new BigDecimal("9999999999.99"))>0) throw new IllegalArgumentException("Turno o monto inicial inválido");
  if(cajas.existsByTiendaIdAndAbiertaTrue(tiendaId)) throw new IllegalArgumentException("La tienda ya tiene una caja abierta. Debe cerrarse antes de abrir otro turno.");
  Usuario cajero=personal(tiendaId).stream().filter(p -> p.getId().equals(cajeroId)).findFirst().orElseThrow(() -> new IllegalArgumentException("Selecciona un trabajador activo como responsable de caja"));
  CajaSesion c=new CajaSesion(); c.setTienda(t); c.setCajero(cajero); c.setOperador(u); c.setFecha(LocalDate.now(ZoneId.of("America/Lima"))); c.setTurno(turno); c.setMontoInicial(monto); c.setAbierta(true); c=cajas.save(c); if(auditoria!=null) auditoria.registrar(u,"Caja abierta","caja/"+c.getId(),null,"Tienda="+t.getNombre()+" turno="+turno+" monto inicial="+monto+" responsable="+cajero.getId()); return c;
 }
 @Transactional
 public CajaSesion validar(Usuario u, Long id) {
  if(id==null) throw new IllegalArgumentException("Primero abre la caja de tu tienda");
  CajaSesion c=cajas.bloquear(id).orElseThrow(() -> new IllegalArgumentException("Caja no encontrada"));
  if(!Boolean.TRUE.equals(c.getAbierta()) || !c.getOperador().getId().equals(u.getId()) || !permitida(u,c.getTienda())) throw new IllegalArgumentException("Caja cerrada o no permitida");
  return c;
 }
 public Usuario vendedor(CajaSesion c, Long id) {
  if(esStand(c.getTienda())) return c.getCajero();
  return personal(c.getTienda().getId()).stream().filter(p -> p.getId().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException("Selecciona el vendedor que atendió esta venta"));
 }
 @Transactional public void cerrar(Usuario u, Long id) { throw new IllegalArgumentException("Cierra la caja mediante el arqueo de efectivo"); }
}
