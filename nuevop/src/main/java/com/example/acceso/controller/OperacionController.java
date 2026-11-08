package com.example.acceso.controller;
import com.example.acceso.model.Usuario;
import com.example.acceso.service.OperacionService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
@Controller @RequestMapping("/operacion")
public class OperacionController {
 @org.springframework.beans.factory.annotation.Autowired private com.example.acceso.service.LoteService lotes;
 @org.springframework.beans.factory.annotation.Autowired private com.example.acceso.service.ReembolsoService reembolsos;
 @org.springframework.beans.factory.annotation.Autowired private com.example.acceso.service.ConciliacionLotesService preparacion;
 @org.springframework.beans.factory.annotation.Autowired private com.example.acceso.service.IntegracionesService integraciones;
 private final OperacionService servicio;
 public OperacionController(OperacionService servicio){this.servicio=servicio;}
 private Usuario admin(HttpSession s){
  if(!(s.getAttribute("usuarioLogeado") instanceof Usuario u))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
  if(u.getCliente()!=null || Boolean.TRUE.equals(u.getCuentaSucursal()) || !(Boolean.TRUE.equals(u.getEsSuperAdmin()) || u.getPerfil()!=null && "administrador".equalsIgnoreCase(u.getPerfil().getNombre())))throw new ResponseStatusException(HttpStatus.FORBIDDEN);
  return u;
 }
 @PostMapping("/pedidos/{id}/reembolsar") public String reembolsar(@PathVariable Long id,@RequestParam String motivo,HttpSession s,RedirectAttributes r){Usuario u=admin(s);try{reembolsos.solicitar(id,u,motivo);r.addFlashAttribute("mensaje","Reembolso solicitado. Comprueba su confirmacion en el pedido antes de considerar el dinero devuelto");}catch(IllegalArgumentException e){r.addFlashAttribute("mensaje",e.getMessage());}return "redirect:/operacion";}
 @PostMapping("/lotes") public String contarLote(@RequestParam Long productoId,@RequestParam Long ubicacionId,@RequestParam String codigo,@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate vencimiento,@RequestParam int contado,@RequestParam String motivo,HttpSession s,RedirectAttributes r){Usuario u=admin(s);try{lotes.contar(u,productoId,ubicacionId,codigo,vencimiento,contado,motivo);r.addFlashAttribute("mensaje","Lote conciliado");}catch(IllegalArgumentException e){r.addFlashAttribute("mensaje",e.getMessage());}return "redirect:/operacion";}
 @GetMapping("/salud") @ResponseBody public java.util.Map<String,Object> salud(HttpSession s){admin(s);try{Integer estado=jdbc.queryForObject("select 1",Integer.class);return java.util.Map.of("estado",Integer.valueOf(1).equals(estado)?"OK":"ERROR","hora",java.time.Instant.now().toString());}catch(RuntimeException e){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Base de datos no disponible");}}
 @org.springframework.beans.factory.annotation.Autowired private org.springframework.jdbc.core.JdbcTemplate jdbc;
 @GetMapping public String pagina(@RequestParam(defaultValue="0") int pagina,HttpSession s,Model model){admin(s);model.addAllAttributes(servicio.panel(pagina));model.addAttribute("lotesHistoricos",preparacion.historicos());model.addAttribute("diferenciasLotes",preparacion.diferencias());model.addAttribute("integraciones",integraciones.estado());return "operacion";}
 @PostMapping("/lotes/preparar") public String preparar(@RequestParam Long productoId,@RequestParam Long ubicacionId,@RequestParam String codigo,@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate vencimiento,@RequestParam int cantidad,HttpSession s,RedirectAttributes r){Usuario u=admin(s);preparacion.preparar(u,productoId,ubicacionId,codigo,vencimiento,cantidad);r.addFlashAttribute("mensaje","Lote preparado sin modificar el stock físico.");return "redirect:/operacion#preparacion-lotes";}
 @PostMapping("/lotes/asignar-historico") public String asignar(@RequestParam Long historicoId,@RequestParam Long ubicacionId,@RequestParam int cantidad,HttpSession s,RedirectAttributes r){Usuario u=admin(s);preparacion.asignarHistorico(u,historicoId,ubicacionId,cantidad);r.addFlashAttribute("mensaje","Lote histórico asignado a la sede seleccionada.");return "redirect:/operacion#preparacion-lotes";}
 @PostMapping("/integraciones/correo") public String probarCorreo(@RequestParam String destino,HttpSession s,RedirectAttributes r)throws Exception {admin(s);integraciones.probarCorreo(destino);r.addFlashAttribute("mensaje","El servidor SMTP aceptó el mensaje de prueba. Confirma su recepción en la bandeja de entrada.");return "redirect:/operacion#integraciones";}
 @PostMapping("/integraciones/mercadopago") public String probarMercadoPago(HttpSession s,RedirectAttributes r){admin(s);integraciones.verificarSandbox();r.addFlashAttribute("mensaje","Cuenta de pruebas de Mercado Pago verificada; no se realizó ningún cobro.");return "redirect:/operacion#integraciones";}
 @PostMapping("/conciliar") public String conciliar(@RequestParam Long productoId,@RequestParam Long ubicacionId,@RequestParam Integer contado,@RequestParam String motivo,HttpSession s,RedirectAttributes r){Usuario u=admin(s);try{servicio.conciliar(u,productoId,ubicacionId,contado,motivo);r.addFlashAttribute("mensaje","Conteo fisico registrado");}catch(IllegalArgumentException e){r.addFlashAttribute("mensaje",e.getMessage());}return "redirect:/operacion";}
}
