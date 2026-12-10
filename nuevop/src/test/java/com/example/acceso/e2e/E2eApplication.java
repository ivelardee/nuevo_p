package com.example.acceso.e2e;

import com.example.acceso.AccesoApplication;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** Solo se compila en test; no publica endpoints de acceso especial ni se incluye en el JAR. */
public class E2eApplication {
    public static void main(String[] args) {
        new SpringApplicationBuilder(AccesoApplication.class, Fixtures.class)
            .run("--spring.config.location=classpath:/application-e2e.properties");
    }
    @TestConfiguration
    public static class Fixtures {
        @Bean @Order(Ordered.LOWEST_PRECEDENCE)
        org.springframework.context.ApplicationListener<org.springframework.boot.context.event.ApplicationReadyEvent> datos(UsuarioRepository users, PerfilRepository roles, ProductoRepository products,
            UbicacionInventarioRepository places, InventarioUbicacionRepository stocks, ClienteRepository clients,
            BCryptPasswordEncoder encoder) {
            return args -> {
                Perfil admin=roles.findAll().stream().filter(p->"Administrador".equals(p.getNombre())).findFirst().orElseGet(()->{Perfil p=new Perfil();p.setNombre("Administrador");p.setEsSuperAdmin(true);return roles.save(p);});
                Perfil restricted=new Perfil();restricted.setNombre("Sin permisos E2E");restricted=roles.save(restricted);
                String password=System.getenv("E2E_PASSWORD");
                if(password==null || password.length()<12)throw new IllegalStateException("Define E2E_PASSWORD con al menos 12 caracteres.");
                Usuario operator=user("operador.e2e",admin,encoder.encode(password));users.save(operator); Usuario worker=user("vendedor.e2e",admin,encoder.encode(password));worker.setTrabajador(true);users.save(worker);
                users.save(user("limitado.e2e",restricted,encoder.encode(password)));
                Cliente customer=new Cliente();customer.setNombre("Cliente de prueba E2E");customer.setDocumento("12345678");customer.setCorreo("cliente-e2e@example.invalid");customer.setCelular("999888777");customer.setDireccion("Direccion de prueba");customer.setEstado(1);clients.save(customer);
                Usuario customerUser=user("cliente.e2e",restricted,encoder.encode(password));customerUser.setCliente(customer);users.save(customerUser);
                Producto product=new Producto();product.setNombre("Producto de prueba E2E");product.setPrecio(10.0);product.setStock(50);product.setEstado(1);product.setCategoria(null);product.setProveedor(null);product.setCodigoBarras("0001234567890");products.save(product);
                for(String pantalla:java.util.List.of("escritorio","movil")) {
                    var tienda=new UbicacionInventario();tienda.setCodigo("E2E-"+pantalla.toUpperCase(java.util.Locale.ROOT));
                    tienda.setNombre("Tienda E2E "+pantalla);tienda.setTipo(UbicacionInventario.Tipo.SUCURSAL);places.save(tienda);
                    Usuario sucursal=user("sucursal."+pantalla+".e2e",admin,encoder.encode(password));sucursal.setCuentaSucursal(true);sucursal.setUbicacionInventario(tienda);users.save(sucursal);
                }
                for(UbicacionInventario place:places.findAll()) {
                    InventarioUbicacion stock=new InventarioUbicacion();stock.setProducto(product);stock.setUbicacion(place);stock.setStock(50);stock.setStockMinimo(5);stocks.save(stock);
                }
            };
        }
        private Usuario user(String login,Perfil perfil,String hash){Usuario u=new Usuario();u.setUsuario(login);u.setNombre(login);u.setCorreo(login+"@example.invalid");u.setClave(hash);u.setPerfil(perfil);u.setEstado(1);return u;}
    }
}

