package com.example.acceso.util;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.example.acceso.model.UbicacionInventario;
import com.example.acceso.service.CajaService;
class IdentidadUbicacionTest {
 @Test void reconoceNombresExistentesAunqueCambieElFormato() {
  assertTrue(IdentidadUbicacion.mismoNombre("BALTA", " Balta "));
  assertTrue(IdentidadUbicacion.mismoNombre("STAND 03", "Stand-3"));
  assertTrue(IdentidadUbicacion.mismoNombre("Almacén General", "ALMACEN GENERAL"));
  assertFalse(IdentidadUbicacion.mismoNombre("STAND 03", "STAND 33"));
  assertFalse(IdentidadUbicacion.mismoNombre(null, ""));
 }
 @Test void reconoceElStandConSuCodigoOriginal() {
  UbicacionInventario u=new UbicacionInventario();u.setCodigo("SUC-1");u.setNombre("STAND 03");assertTrue(CajaService.esStand(u));
  u.setNombre("BALTA");assertFalse(CajaService.esStand(u));
 }
}
