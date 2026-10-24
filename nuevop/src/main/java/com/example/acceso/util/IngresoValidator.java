package com.example.acceso.util;
import java.time.*;
public final class IngresoValidator {
 private IngresoValidator() {}
 public static void validar(String lote,LocalDate vencimiento) {
  if(lote==null || lote.isBlank() || lote.trim().length()>100) throw new IllegalArgumentException("Ingrese un lote de hasta 100 caracteres.");
  if(vencimiento==null || vencimiento.isBefore(LocalDate.now(ZoneId.of("America/Lima")))) throw new IllegalArgumentException("Ingrese una fecha de vencimiento vigente.");
 }
}
