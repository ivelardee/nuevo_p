package com.example.acceso.service;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;
class ContenidoInicioServiceTest {
 @TempDir Path dir;
 ContenidoInicioService service() { return new ContenidoInicioService(new ObjectMapper(), dir.toString()); }
 @Test void persisteEmpresaYVideoYElimina() throws Exception {
  var s=service(); s.empresa("Nuestra historia");
  byte[] bytes={0,0,0,24,102,116,121,112,105,115,111,109};
  s.subir("Mi video", "Descripción",new MockMultipartFile("video","../../video.mp4","video/mp4",bytes));
  var persisted=service().leer();
  assertEquals("Nuestra historia",persisted.empresa()); assertEquals(1,persisted.videos().size());
  var v=persisted.videos().getFirst(); assertNotNull(s.archivo(v.archivo())); assertNull(s.archivo("../contenido.json"));
  s.eliminar(v.id()); assertTrue(service().leer().videos().isEmpty()); assertNull(s.archivo(v.archivo()));
 }
 @Test void rechazaArchivoDisfrazadoYTextoVacio() {
  var s=service();
  assertThrows(IllegalArgumentException.class,()->s.subir("Falso","",new MockMultipartFile("video","falso.mp4","video/mp4","<script>bad</script>".getBytes())));
  assertThrows(IllegalArgumentException.class,()->s.empresa(" "));
 }
 @Test void migraContenidoAnteriorYConservaTextosAlEditarEmpresaYVideos() throws Exception {
  java.nio.file.Files.writeString(dir.resolve("contenido.json"),"{\"empresa\":\"Historia anterior\",\"videos\":[]}");
  var s=service();assertEquals("Historia anterior",s.leer().empresa());
  assertEquals("Nosotros",s.leer().textos().get("navNosotros"));
  s.textos(java.util.Map.of("heroTitulo","Tu nueva portada","bienestarTitulo","Aprende cada día"));
  s.empresa("Nueva historia");
  byte[] bytes={0,0,0,24,102,116,121,112,105,115,111,109};
  s.subir("Primer título","Descripción",new MockMultipartFile("video","video.mp4","video/mp4",bytes));
  var video=s.leer().videos().getFirst();
  s.editarVideo(video.id(),"Título editado","Descripción editada");
  assertEquals(video.archivo(),s.leer().videos().getFirst().archivo());
  assertEquals("Título editado",s.leer().videos().getFirst().titulo());
  assertNotNull(s.archivo(video.archivo()));
  s.eliminar(video.id());
  var persisted=service().leer();
  assertEquals("Tu nueva portada",persisted.textos().get("heroTitulo"));
  assertEquals("Aprende cada día",persisted.textos().get("bienestarTitulo"));
  assertEquals("Nueva historia",persisted.empresa());
 }
 @Test void rechazaEnlacesInsegurosCamposDesconocidosYTextosLargosSinGuardarParcialmente() throws Exception {
  var s=service();
  assertThrows(IllegalArgumentException.class,()->s.textos(java.util.Map.of("tarjeta1Url","javascript:alert(1)")));
  assertThrows(IllegalArgumentException.class,()->s.textos(java.util.Map.of("tarjeta1Url","//ejemplo.com")));
  assertThrows(IllegalArgumentException.class,()->s.textos(java.util.Map.of("desconocido","dato")));
  assertThrows(IllegalArgumentException.class,()->s.textos(java.util.Map.of("heroTitulo","x".repeat(241))));
  assertThrows(IllegalArgumentException.class,()->s.textos(java.util.Map.of("navNosotros"," ")));
  assertFalse(java.nio.file.Files.exists(dir.resolve("contenido.json")));
  s.textos(java.util.Map.of("heroTitulo","<script>alert(1)</script>","tarjeta1Url","https://example.com/fuente","bienestarAviso",""));
  assertEquals("<script>alert(1)</script>",service().leer().textos().get("heroTitulo"));
  assertEquals("",service().leer().textos().get("bienestarAviso"));
 }
}
