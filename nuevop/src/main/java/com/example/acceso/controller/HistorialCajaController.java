package com.example.acceso.controller;
import com.example.acceso.model.Usuario;
import com.example.acceso.service.*;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
@Controller @RequestMapping("/ventas/caja/historial")
public class HistorialCajaController {
 private final HistorialCajaService historial;private final CajaService cajas;
 public HistorialCajaController(HistorialCajaService h,CajaService c){historial=h;cajas=c;}
 private Usuario usuario(HttpSession s){
  if(!(s.getAttribute("usuarioLogeado") instanceof Usuario u))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
  if(u.getCliente()!=null || !(HistorialCajaService.administrador(u) || PermissionUtil.puedeVer(s,"Nueva Venta") || PermissionUtil.puedeVer(s,"Historial de Ventas")))throw new ResponseStatusException(HttpStatus.FORBIDDEN);
  return u;
 }
 @ExceptionHandler(ResponseStatusException.class) public ResponseEntity<java.util.Map<String,String>> error(ResponseStatusException e){return ResponseEntity.status(e.getStatusCode()).body(java.util.Map.of("message",e.getReason()==null?"Acceso no permitido":e.getReason()));}
 @GetMapping public String listar(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate desde,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate hasta,@RequestParam(required=false) Long tiendaId,@RequestParam(required=false) Boolean abierta,@RequestParam(defaultValue="0") int pagina,HttpSession s,Model m){Usuario u=usuario(s);m.addAttribute("cajas",historial.listar(u,desde,hasta,tiendaId,abierta,pagina));m.addAttribute("tiendas",cajas.tiendas(u).stream().filter(t->!Boolean.TRUE.equals(u.getCuentaSucursal()) || u.getUbicacionInventario()!=null && java.util.Objects.equals(u.getUbicacionInventario().getId(),t.getId())).toList());m.addAttribute("desde",desde);m.addAttribute("hasta",hasta);m.addAttribute("tiendaId",tiendaId);m.addAttribute("abierta",abierta);return "cajas-historial";}
 @GetMapping("/{id}") public String detalle(@PathVariable Long id,HttpSession s,Model m){m.addAttribute("reporte",historial.detalle(usuario(s),id));return "caja-detalle";}
 @GetMapping("/{id}/excel") @ResponseBody public ResponseEntity<byte[]> excel(@PathVariable Long id,HttpSession s){var r=historial.detalle(usuario(s),id);return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")).header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename("caja-"+id+"-"+r.caja().fecha()+".xlsx").build().toString()).header(HttpHeaders.CACHE_CONTROL,"no-store").body(historial.excel(r));}
 @GetMapping("/{id}/pdf") @ResponseBody public ResponseEntity<byte[]> pdf(@PathVariable Long id,@RequestParam(defaultValue="false") boolean ticket,@RequestParam(defaultValue="true") boolean descargar,HttpSession s){var r=historial.detalle(usuario(s),id);return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header(HttpHeaders.CONTENT_DISPOSITION,(descargar?ContentDisposition.attachment():ContentDisposition.inline()).filename("caja-"+id+"-"+r.caja().fecha()+(ticket?"-ticket":"")+".pdf").build().toString()).header(HttpHeaders.CACHE_CONTROL,"no-store").body(ticket?com.example.acceso.util.HistorialCajaPdf.ticket(r):com.example.acceso.util.HistorialCajaPdf.crear(r));}
}
