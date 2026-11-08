package com.example.acceso.controller;
import com.example.acceso.config.PermisosModuloInterceptor;
import com.example.acceso.model.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import org.springframework.web.method.HandlerMethod;
import static org.junit.jupiter.api.Assertions.*;
class PermisosModuloTest {
    private final PermisosModuloInterceptor guard = new PermisosModuloInterceptor();
    private MockHttpSession session(String opcion,boolean ver,boolean crear){var s=new MockHttpSession();s.setAttribute("usuarioLogeado",new Usuario());if(opcion!=null){var p=new Permiso();p.setOpcion(new Opcion(opcion));p.setPuedeVer(ver);p.setPuedeCrear(crear);s.setAttribute("misPermisos",java.util.List.of(p));}return s;}
    @Test void apiDeProductosNoSeAbreSoloPorEstarAutenticado()throws Exception {
        var request=new MockHttpServletRequest("GET","/productos/api/listar");request.setSession(session(null,false,false));var response=new MockHttpServletResponse();
        assertFalse(guard.preHandle(request,response,new HandlerMethod(new ProductoController(),"listarAPI")));
        assertEquals(403,response.getStatus());
    }
    @Test void vendedorPuedeCargarProductosSinPermisoDeAdministrarlos()throws Exception {
        var request=new MockHttpServletRequest("GET","/productos/api/listar");request.setSession(session("Nueva Venta",false,true));
        assertTrue(guard.preHandle(request,new MockHttpServletResponse(),new HandlerMethod(new ProductoController(),"listarAPI")));
        var adminRequest=new MockHttpServletRequest("GET","/productos/api/stock-bajo");adminRequest.setSession(request.getSession());
        assertFalse(guard.preHandle(adminRequest,new MockHttpServletResponse(),new HandlerMethod(new ProductoController(),"obtenerProductosStockBajo")));
    }
    @Test void permisosAceptanAcentosConsistentesYRechazanSesionesVacias() {
        var s=session("Gestion de Productos",true,false);
        assertTrue(com.example.acceso.util.PermissionUtil.puedeVer(s,"Gestión de Productos"));
        assertFalse(com.example.acceso.util.PermissionUtil.puedeEditar(s,"Gestión de Productos"));
        assertFalse(com.example.acceso.util.PermissionUtil.puedeVer(null,"Gestión de Productos"));
    }
}
