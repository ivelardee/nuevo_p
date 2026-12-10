package com.example.acceso.revision;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

/** Ejecuta las mismas regresiones en una base MySQL propia, temporal y eliminada al terminar. */
@EnabledIfSystemProperty(named="revision.mysql",matches="true")
class RevisionFinalMysqlRegresionTest extends RevisionFinalRegresionTest {
 private static MysqlTemporal mysql;
 private static synchronized MysqlTemporal mysql(){if(mysql==null)mysql=new MysqlTemporal();return mysql;}
 @DynamicPropertySource static void configurar(DynamicPropertyRegistry r){
  var m=mysql();r.add("spring.datasource.url",()->m.url);r.add("spring.datasource.username",()->m.usuario);r.add("spring.datasource.password",()->m.clave);
  r.add("spring.datasource.driver-class-name",()->"com.mysql.cj.jdbc.Driver");r.add("spring.jpa.database-platform",()->"org.hibernate.dialect.MySQLDialect");r.add("spring.jpa.hibernate.ddl-auto",()->"validate");r.add("spring.flyway.enabled",()->"false");
 }
 @BeforeAll static void prepararEvidencia(){evidencia.clear();archivoEvidencia="target/cuatro-mysql-evidencia.json";}
 @AfterAll static void cerrar(){if(mysql!=null)mysql.close();}
 private static final class MysqlTemporal {
  String usuario,clave,url,schema;Connection servidor;boolean creada,cerrada;
  final Map<String,Object> resumen=new LinkedHashMap<>();
  MysqlTemporal(){
   try{
    var props=new Properties();for(var p:List.of(Path.of("src/main/resources/application.properties"),Path.of("application-secrets.properties")))if(Files.exists(p))try(var in=Files.newBufferedReader(p)){props.load(in);}
    usuario=resolver(props.getProperty("spring.datasource.username"));clave=resolver(props.getProperty("spring.datasource.password"));
    var matcher=java.util.regex.Pattern.compile("^(jdbc:mysql://(?:localhost|127\\.0\\.0\\.1)(?::[0-9]+)?/)[^?]*(?:\\?.*)?$").matcher(resolver(props.getProperty("spring.datasource.url")));
    if(!matcher.matches())throw new IllegalArgumentException("Solo se admite MySQL local.");String base=matcher.group(1);
    schema="nt_fix_final_"+UUID.randomUUID().toString().replace("-","").substring(0,12);validar();url=base+schema;
    servidor=java.sql.DriverManager.getConnection(base,usuario,clave);resumen.put("versionMysql",servidor.getMetaData().getDatabaseProductVersion());
    try(var st=servidor.createStatement()){st.executeUpdate("CREATE DATABASE "+schema+" CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");}creada=true;
    Runtime.getRuntime().addShutdownHook(new Thread(this::close,"limpiar-mysql-regresion"));
    var migraciones=org.flywaydb.core.Flyway.configure().dataSource(url,usuario,clave).locations("filesystem:src/main/resources/db/migration").cleanDisabled(true).load().migrate();resumen.put("migraciones",migraciones.migrationsExecuted);
   }catch(Exception e){close();throw new IllegalStateException("No se pudo preparar MySQL aislado: "+e.getClass().getSimpleName());}
  }
  private void validar(){if(schema==null||!schema.matches("nt_fix_final_[a-f0-9]{12}"))throw new IllegalStateException("Nombre de base temporal invalido.");}
  synchronized void close(){
   if(cerrada)return;cerrada=true;
   try{if(creada){validar();try(var st=servidor.createStatement()){st.executeUpdate("DROP DATABASE "+schema);}resumen.put("baseTemporalEliminada",true);}}
   catch(Exception e){resumen.put("baseTemporalEliminada",false);}
   finally{try{if(servidor!=null)servidor.close();Files.createDirectories(Path.of("target"));Files.writeString(Path.of("target/cuatro-mysql-entorno.json"),new com.fasterxml.jackson.databind.ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsString(resumen));}catch(Exception e){System.err.println("Revisar limpieza del entorno MySQL temporal.");}}
  }
  private static String resolver(String v){if(v==null)return "";if(v.startsWith("${")&&v.endsWith("}")){String s=v.substring(2,v.length()-1);int i=s.indexOf(':');return System.getenv().getOrDefault(i<0?s:s.substring(0,i),i<0?"":s.substring(i+1));}return v;}
 }
}
