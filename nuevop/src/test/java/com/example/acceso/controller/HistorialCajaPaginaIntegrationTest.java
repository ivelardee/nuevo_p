package com.example.acceso.controller;

import com.example.acceso.repository.CajaSesionRepository;
import com.example.acceso.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties="spring.jpa.hibernate.ddl-auto=validate")
@AutoConfigureMockMvc
@Transactional
@EnabledIfSystemProperty(named="test.mysql", matches="true")
class HistorialCajaPaginaIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UsuarioRepository usuarios;
    @Autowired CajaSesionRepository cajas;
    private MockHttpSession sesion(){
        var admin=usuarios.findByUsuario("admin").orElseThrow();
        var session=new MockHttpSession();session.setAttribute("usuarioLogeado",admin);
        session.setAttribute("misPermisos",admin.getPerfil().getPermisos());return session;
    }
    @Test void historialYFiltrosCarganConElEstiloCompartido() throws Exception {
        for(String filtro:new String[]{"", "?desde=&hasta=&tiendaId=&abierta=", "?abierta=false", "?abierta=true"})
            mvc.perform(get("/ventas/caja/historial"+filtro).session(sesion()))
                .andExpect(status().isOk()).andExpect(view().name("cajas-historial"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("module-page module-sales")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("module-page-header")));
    }
    @Test void detallesHistoricosExistentesCargan() throws Exception {
        for(var caja:cajas.findAll())
            mvc.perform(get("/ventas/caja/historial/"+caja.getId()).session(sesion()))
                .andExpect(status().isOk()).andExpect(view().name("caja-detalle"));
    }
    @Test void pdfDeCadaCajaRealSeDescarga() throws Exception {
        for(var caja:cajas.findAll())
            mvc.perform(get("/ventas/caja/historial/"+caja.getId()+"/pdf").session(sesion()))
                .andExpect(status().isOk()).andExpect(content().contentType("application/pdf"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment;")))
                .andExpect(result -> org.junit.jupiter.api.Assertions.assertTrue(
                    new String(result.getResponse().getContentAsByteArray(),java.nio.charset.StandardCharsets.ISO_8859_1).startsWith("%PDF-")));
    }
    @Test void ticketDeCadaCajaRealSeVisualiza() throws Exception {
        for(var caja:cajas.findAll())
            mvc.perform(get("/ventas/caja/historial/"+caja.getId()+"/pdf").param("ticket","true").param("descargar","false").session(sesion()))
                .andExpect(status().isOk()).andExpect(content().contentType("application/pdf"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("inline;")))
                .andExpect(result -> {
                    try(var pdf=new com.itextpdf.kernel.pdf.PdfDocument(new com.itextpdf.kernel.pdf.PdfReader(new java.io.ByteArrayInputStream(result.getResponse().getContentAsByteArray())))) {
                        org.junit.jupiter.api.Assertions.assertEquals(com.example.acceso.util.TicketPdf.ANCHO,pdf.getPage(1).getPageSize().getWidth(),0.1);
                    }
                });
    }
}
