package com.example.acceso.controller;

import com.example.acceso.model.Usuario;
import com.example.acceso.service.*;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

@Controller
@RequestMapping("/mis-pedidos/{id}/mercadopago")
public class MercadoPagoController {
    private final MercadoPagoService pagos;
    public MercadoPagoController(MercadoPagoService pagos) {this.pagos=pagos;}
    private Usuario usuario(HttpSession session) {return (Usuario)session.getAttribute("usuarioLogeado");}
    @GetMapping
    public String pagina(@PathVariable Long id,HttpSession session,Model model) {
        model.addAllAttributes(pagos.resumenPedido(id,usuario(session)));
        synchronized(session) {
            if(session.getAttribute("mpCsrf")==null)session.setAttribute("mpCsrf",UUID.randomUUID().toString());
        }
        model.addAttribute("pedidoId",id);model.addAttribute("mpCsrf",session.getAttribute("mpCsrf"));
        return "pago-mercadopago";
    }
    private void csrf(HttpSession session,String token) {
        Object esperado=session.getAttribute("mpCsrf");
        if(esperado==null || token==null || !MessageDigest.isEqual(esperado.toString().getBytes(StandardCharsets.UTF_8),token.getBytes(StandardCharsets.UTF_8)))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Recarga la página para continuar.");
    }
    @PostMapping("/iniciar") @ResponseBody
    public Map<String,Object> iniciar(@PathVariable Long id,HttpSession s,@RequestHeader(value="X-MP-CSRF",required=false) String token) {csrf(s,token);return pagos.iniciar(id,usuario(s),false);}
    @PostMapping("/reintentar") @ResponseBody
    public Map<String,Object> reintentar(@PathVariable Long id,HttpSession s,@RequestHeader(value="X-MP-CSRF",required=false) String token) {csrf(s,token);return pagos.iniciar(id,usuario(s),true);}
    @PostMapping("/actualizar") @ResponseBody
    public Map<String,Object> actualizar(@PathVariable Long id,HttpSession s,@RequestHeader(value="X-MP-CSRF",required=false) String token) {csrf(s,token);return pagos.actualizar(id,usuario(s));}
    @PostMapping("/tarjeta") @ResponseBody
    public Map<String,Object> tarjeta(@PathVariable Long id,HttpSession s,@RequestHeader(value="X-MP-CSRF",required=false) String token,@Valid @RequestBody MercadoPagoService.Tarjeta datos) {csrf(s,token);return pagos.pagar(id,datos,usuario(s));}
    @PostMapping("/yape") @ResponseBody
    public Map<String,Object> yape(@PathVariable Long id,HttpSession s,@RequestHeader(value="X-MP-CSRF",required=false) String token,@Valid @RequestBody MercadoPagoService.Yape datos) {csrf(s,token);return pagos.pagarYape(id,datos,usuario(s));}
    @ExceptionHandler(ResponseStatusException.class) @ResponseBody
    public ResponseEntity<Map<String,String>> error(ResponseStatusException e) {return ResponseEntity.status(e.getStatusCode()).body(Map.of("message",Objects.requireNonNullElse(e.getReason(),"No se pudo continuar.")));}
    @ExceptionHandler(MercadoPagoClient.Fallo.class) @ResponseBody
    public ResponseEntity<Map<String,String>> proveedor(MercadoPagoClient.Fallo e) {return ResponseEntity.status(502).body(Map.of("message",e.getMessage()));}
    @ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class) @ResponseBody
    public ResponseEntity<Map<String,String>> invalido() {return ResponseEntity.badRequest().body(Map.of("message","Revisa los datos del formulario de pago."));}
}
