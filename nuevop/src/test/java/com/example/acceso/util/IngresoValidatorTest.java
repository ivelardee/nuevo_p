package com.example.acceso.util;
import org.junit.jupiter.api.Test;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
class IngresoValidatorTest {
 @Test void exigeLoteYVencimientoVigente() {
  LocalDate hoy=LocalDate.now(ZoneId.of("America/Lima"));
  assertThrows(IllegalArgumentException.class,()->IngresoValidator.validar("",hoy));
  assertThrows(IllegalArgumentException.class,()->IngresoValidator.validar("L1",null));
  assertThrows(IllegalArgumentException.class,()->IngresoValidator.validar("L1",hoy.minusDays(1)));
  assertDoesNotThrow(()->IngresoValidator.validar("L1",hoy));
 }
}
