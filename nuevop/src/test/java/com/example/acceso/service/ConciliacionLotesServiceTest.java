package com.example.acceso.service;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
@DataJpaTest(showSql=false,properties={"spring.jpa.database-platform=org.hibernate.dialect.H2Dialect","spring.jpa.hibernate.ddl-auto=create-drop","app.lotes.enabled=false"})
@Import({ConciliacionLotesService.class,AuditoriaService.class})
class ConciliacionLotesServiceTest {
 @Autowired EntityManager em; @Autowired ConciliacionLotesService service; @Autowired LoteStockRepository lotes; @Autowired JdbcTemplate jdbc;
 Producto producto; UbicacionInventario sede; InventarioUbicacion stock; Usuario usuario;
 @BeforeEach void datos(){producto=new Producto();producto.setNombre("Lote prueba");producto.setEstado(1);producto.setStock(10);producto.setCategoria(null);producto.setProveedor(null);em.persist(producto);sede=new UbicacionInventario();sede.setCodigo("L-TEST");sede.setNombre("Sede prueba");sede.setTipo(UbicacionInventario.Tipo.SUCURSAL);sede.setActivo(true);em.persist(sede);stock=new InventarioUbicacion();stock.setProducto(producto);stock.setUbicacion(sede);stock.setStock(10);em.persist(stock);usuario=new Usuario();usuario.setUsuario("lotes-test");usuario.setNombre("Prueba");usuario.setClave("hash");em.persist(usuario);em.flush();}
 @Test void prepararNoModificaStockFisicoYDetectaDiferencias(){service.preparar(usuario,producto.getId(),sede.getId(),"L-1",LocalDate.of(2027,1,1),8);assertEquals(10,stock.getStock());assertEquals(10,producto.getStock());assertEquals(1,service.diferencias().size());service.preparar(usuario,producto.getId(),sede.getId(),"L-1",LocalDate.of(2027,1,1),10);assertTrue(service.diferencias().isEmpty());assertEquals(1,lotes.count());}
 @Test void rechazaCantidadesSuperioresAlInventario(){assertThrows(IllegalArgumentException.class,()->service.preparar(usuario,producto.getId(),sede.getId(),"L-1",LocalDate.of(2027,1,1),11));assertEquals(0,lotes.count());assertEquals(10,stock.getStock());}
 @Test void noReasignaVencimientoDeUnLote(){service.preparar(usuario,producto.getId(),sede.getId(),"L-1",LocalDate.of(2027,1,1),5);assertThrows(IllegalArgumentException.class,()->service.preparar(usuario,producto.getId(),sede.getId(),"L-1",LocalDate.of(2028,1,1),5));}
}
