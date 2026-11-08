package com.example.acceso.controller;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
class ImagenControllerTest {
 @TempDir Path temporal;
 @Test void usaLaRutaConfiguradaYAdmiteSubcarpetasSinDependerDelDirectorioDeJava()throws Exception {Path producto=temporal.resolve("productos");Files.createDirectories(producto.resolve("p1"));Files.write(producto.resolve("p1/foto.png"),new byte[]{1,2,3});var c=new ImagenController(producto.toString(),temporal.toString(),temporal.toString(),temporal.toString(),temporal.toString());var respuesta=c.subcarpeta("productos","p1","foto.png");assertEquals(200,respuesta.getStatusCode().value());try(var stream=respuesta.getBody().getInputStream()){assertArrayEquals(new byte[]{1,2,3},stream.readAllBytes());}}
 @Test void rechazaRutasFueraDeLaCarpetaConfigurada()throws Exception {var c=new ImagenController(temporal.toString(),temporal.toString(),temporal.toString(),temporal.toString(),temporal.toString());assertEquals(404,c.subcarpeta("productos","..","privado.txt").getStatusCode().value());assertEquals(404,c.imagen("desconocida","foto.png").getStatusCode().value());}
}
