package com.example.acceso.controller;
import com.example.acceso.model.*;
import com.example.acceso.service.*;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.time.*;
@Controller @RequestMapping("/produccion")
public class ProduccionController {
 private final ProduccionService service;private final ProductoService productos;
 public ProduccionController(ProduccionService s,ProductoService p){service=s;productos=p;}
 private Usuario usuario(HttpSession s,boolean editar){if(!(s.getAttribute("usuarioLogeado") instanceof Usuario u))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);boolean permiso=editar?PermissionUtil.puedeEditar(s,"Gestión de Productos"):PermissionUtil.puedeVer(s,"Gestión de Productos");if(!permiso)throw new ResponseStatusException(HttpStatus.FORBIDDEN);return u;}
 @GetMapping public String ver(@RequestParam(required=false) String mes,HttpSession s,Model m){if (!(s.getAttribute("usuarioLogeado") instanceof Usuario)) return "redirect:/login"; if (!PermissionUtil.puedeVer(s,"Gestión de Productos")) return "redirect:/?error=sinPermiso"; Usuario u=usuario(s,false);YearMonth periodo;try{periodo=mes==null?YearMonth.now(ZoneId.of("America/Lima")):YearMonth.parse(mes);}catch(Exception e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Mes inválido");}m.addAttribute("mes",periodo);m.addAttribute("ubicaciones",service.ubicaciones(u));m.addAttribute("responsables",service.responsables(u));m.addAttribute("productos",productos.listarActivos());m.addAttribute("consumos",service.consumos(u,periodo,null));m.addAttribute("puedeRegistrar",PermissionUtil.puedeEditar(s,"Gestión de Productos"));return "produccion";}
 @PostMapping public String registrar(@RequestParam Long ubicacionId,@RequestParam Long productoId,@RequestParam Long responsableId,@RequestParam Integer cantidad,@RequestParam(required=false) String observacion,HttpSession s,RedirectAttributes ra){if (!(s.getAttribute("usuarioLogeado") instanceof Usuario)) return "redirect:/login"; if (!PermissionUtil.puedeEditar(s,"Gestión de Productos")) return "redirect:/?error=sinPermiso"; Usuario u=usuario(s,true);try{service.consumir(u,ubicacionId,productoId,responsableId,cantidad,observacion);ra.addFlashAttribute("success","Consumo registrado y stock actualizado.");}catch(IllegalArgumentException e){ra.addFlashAttribute("error",e.getMessage());}return "redirect:/produccion";}
}
