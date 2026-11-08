package com.example.acceso.controller;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
@RestController
public class ImagenController {
 private final Map<String,Path> directorios;
 public ImagenController(@Value("${file.upload-dir-productos:imagenes/productos/}") String productos,
  @Value("${file.upload-dir-usuarios:imagenes/usuarios/}") String usuarios,
  @Value("${file.upload-dir-slider:imagenes/slider/}") String slider,
  @Value("${file.upload-dir-logo:imagenes/logo/}") String logo,
  @Value("${file.upload-dir-pagos:imagenes/pagos/}") String pagos){
  directorios=Map.of("productos",Path.of(productos).toAbsolutePath().normalize(),"usuarios",Path.of(usuarios).toAbsolutePath().normalize(),"slider",Path.of(slider).toAbsolutePath().normalize(),"logo",Path.of(logo).toAbsolutePath().normalize(),"pagos",Path.of(pagos).toAbsolutePath().normalize());
 }
 @GetMapping("/imagenes/{carpeta}/{archivo:.+}") public ResponseEntity<Resource> imagen(@PathVariable String carpeta,@PathVariable String archivo)throws IOException{return responder(carpeta,archivo);}
 @GetMapping("/imagenes/{carpeta}/{subcarpeta}/{archivo:.+}") public ResponseEntity<Resource> subcarpeta(@PathVariable String carpeta,@PathVariable String subcarpeta,@PathVariable String archivo)throws IOException{return responder(carpeta,subcarpeta+"/"+archivo);}
 private ResponseEntity<Resource> responder(String carpeta,String relativo)throws IOException{
  Path base=directorios.get(carpeta);
  if(base==null || relativo.contains("..") || relativo.contains("\\"))return ResponseEntity.notFound().build();
  Path ruta=base.resolve(relativo).normalize();if(!ruta.startsWith(base))return ResponseEntity.notFound().build();
  Resource recurso=null;
  if(Files.isRegularFile(ruta) && ruta.toRealPath().startsWith(base.toRealPath()))recurso=new UrlResource(ruta.toUri());
  if(recurso==null){Resource estatico=new ClassPathResource("static/imagenes/"+carpeta+"/"+relativo);if(estatico.exists() && estatico.isReadable())recurso=estatico;}
  if(recurso==null)return ResponseEntity.notFound().build();
  MediaType tipo=MediaTypeFactory.getMediaType(relativo).orElse(MediaType.APPLICATION_OCTET_STREAM);
  return ResponseEntity.ok().contentType(tipo).body(recurso);
 }
}
