package com.example.acceso.controller;

import com.example.acceso.model.*;
import com.example.acceso.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProductoEtiquetaControllerTest {
    @Test void etiquetaExigePermisoYPermiteDescargarOAbrirPdf() throws Exception {
        ProductoController controller=new ProductoController();
        ProductoService productos=mock(ProductoService.class);EtiquetaProductoService etiquetas=mock(EtiquetaProductoService.class);
        ReflectionTestUtils.setField(controller,"productoService",productos);ReflectionTestUtils.setField(controller,"etiquetas",etiquetas);
        var mvc=MockMvcBuilders.standaloneSetup(controller).build();
        mvc.perform(get("/productos/1/etiqueta")).andExpect(status().isForbidden());
        mvc.perform(post("/productos/1/etiqueta")).andExpect(status().isForbidden());verifyNoInteractions(productos,etiquetas);
        Usuario user=new Usuario();Perfil perfil=new Perfil();perfil.setNombre("administrador");perfil.setEsSuperAdmin(true);user.setPerfil(perfil);
        MockHttpSession session=new MockHttpSession();session.setAttribute("usuarioLogeado",user);
        Producto p=new Producto();p.setId(1L);when(productos.buscarPorId(1L)).thenReturn(p);
        when(productos.asegurarCodigo(1L)).thenReturn(p);when(etiquetas.generar(p)).thenReturn("%PDF".getBytes());
        mvc.perform(get("/productos/1/etiqueta").session(session)).andExpect(status().isOk())
            .andExpect(header().string("Content-Disposition","attachment; filename=etiqueta-producto-1.pdf"));
        mvc.perform(get("/productos/1/etiqueta").param("descargar","false").session(session)).andExpect(status().isOk())
            .andExpect(header().string("Content-Disposition","inline; filename=etiqueta-producto-1.pdf"));
        mvc.perform(post("/productos/1/etiqueta").session(session)).andExpect(status().isOk());
        verify(productos).asegurarCodigo(1L);
    }
}
