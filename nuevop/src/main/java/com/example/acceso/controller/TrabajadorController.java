package com.example.acceso.controller;
import com.example.acceso.model.*;
import com.example.acceso.service.TrabajadorService;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
@Controller @RequestMapping("/trabajadores")
public class TrabajadorController {
 private final TrabajadorService service;public TrabajadorController(TrabajadorService s){service=s;}
 @GetMapping public String listar(HttpSession s,Model m){if(s.getAttribute("usuarioLogeado")==null)return "redirect:/login";if(!PermissionUtil.puedeVer(s,"Gestión de Usuarios"))return "redirect:/?error=sinPermiso";m.addAttribute("trabajadores",service.listar());m.addAttribute("puedeCrear",PermissionUtil.puedeCrear(s,"Gestión de Usuarios"));m.addAttribute("puedeEditar",PermissionUtil.puedeEditar(s,"Gestión de Usuarios"));return "trabajadores";}
 @PostMapping("/guardar") public String guardar(@RequestParam(required=false) Long id,@RequestParam String nombre,@RequestParam String dni,HttpSession s,RedirectAttributes ra){if(s.getAttribute("usuarioLogeado")==null)return "redirect:/login";if(!(id==null?PermissionUtil.puedeCrear(s,"Gestión de Usuarios"):PermissionUtil.puedeEditar(s,"Gestión de Usuarios")))return "redirect:/?error=sinPermiso";try{service.guardar(id,nombre,dni);ra.addFlashAttribute("success","Trabajador guardado. Los trabajadores activos aparecen en Responsable de caja y Vendedor.");}catch(org.springframework.dao.DataIntegrityViolationException e){ra.addFlashAttribute("error","Este DNI ya está registrado en otro trabajador.");}catch(IllegalArgumentException e){ra.addFlashAttribute("error",e.getMessage());}return "redirect:/trabajadores";}
}
