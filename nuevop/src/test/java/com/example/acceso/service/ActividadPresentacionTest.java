package com.example.acceso.service;

import com.example.acceso.model.EventoAuditoria;
import com.example.acceso.util.ActividadPresentacion;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ActividadPresentacionTest {
 private final ActividadPresentacion vista=new ActividadPresentacion();
 @Test void separaNombreDocumentoYEstadoDeRegistrosExistentes(){
  var campos=vista.campos("Nombre=VELARDE DE LA TORRE, JESUS ANSELMO documento=30762657 estado=1","cliente/8");
  assertEquals("VELARDE DE LA TORRE, JESUS ANSELMO",campos.get(0).valor());assertEquals("DNI",campos.get(1).etiqueta());assertEquals("Activo",campos.get(2).valor());
 }
 @Test void reconoceRucYEliminado(){var c=vista.campos("Nombre=EMPRESA SAC documento=20123456789 estado=2","cliente/1");assertEquals("RUC",c.get(1).etiqueta());assertEquals("Eliminado",c.get(2).valor());}
 @Test void conservaDetalleDesconocidoSinInventarEstado(){assertEquals("texto original",vista.campos("texto original","venta/1").getFirst().valor());assertTrue(vista.campos(null,"cliente/1").isEmpty());}
 @Test void solicitudHttpNoSePresentaComoExitoDeNegocio(){var e=new EventoAuditoria();e.setAccion("Solicitud HTTP: POST");assertFalse(vista.resumen(e).contains("correctamente"));e.setAccion("Cliente creado");assertEquals("Cliente registrado correctamente",vista.resumen(e));}
 @Test void tablaRenderizaDetallesYEscapaTexto() throws Exception {
  var app=new org.springframework.context.support.StaticApplicationContext();app.getBeanFactory().registerSingleton("actividadPresentacion",vista);app.refresh();
  var engine=new org.thymeleaf.spring6.SpringTemplateEngine();engine.setTemplateResolver(new org.thymeleaf.templateresolver.StringTemplateResolver());
  var ctx=new org.thymeleaf.context.Context();
  ctx.setVariable(org.thymeleaf.spring6.expression.ThymeleafEvaluationContext.THYMELEAF_EVALUATION_CONTEXT_CONTEXT_VARIABLE_NAME,new org.thymeleaf.spring6.expression.ThymeleafEvaluationContext(app,null));
  var e=new EventoAuditoria();e.setAccion("Cliente creado");e.setRecurso("cliente/1");e.setUsuario("admin");e.setPosterior("Nombre=<script>alert(1)</script> documento=30762657 estado=1");
  ctx.setVariable("eventos",new org.springframework.data.domain.PageImpl<>(java.util.List.of(e)));
  var source=java.nio.file.Files.readString(java.nio.file.Path.of("src/main/resources/templates/actividades.html"));
  String tabla=source.substring(source.indexOf("<section class=\"activity-panel\""),source.indexOf("<nav class=\"d-flex"));
  String html=engine.process(tabla,ctx);
  assertTrue(html.contains("Se a\u00f1adi\u00f3 el cliente"));assertTrue(html.contains("30762657"));assertTrue(html.contains("&lt;script&gt;"));assertFalse(html.contains("<script>alert"));assertFalse(html.contains("<details"));assertTrue(html.contains("No registrada"));app.close();
 }
}
