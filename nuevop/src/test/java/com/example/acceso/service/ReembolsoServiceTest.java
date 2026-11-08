package com.example.acceso.service;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
class ReembolsoServiceTest {
 @Test void soloConfirmaReembolsoCompletoDeLaOrdenEsperada()throws Exception{
  var r=new ObjectMapper().readTree("""
  {"id":"ORD1","status":"processed","status_detail":"refunded","transactions":{"refunds":[{"status":"processed","amount":"40"},{"status":"processed","amount":"60"}]}}
  """);
  assertTrue(ReembolsoService.confirmado("ORD1",new BigDecimal("100"),r));
  assertFalse(ReembolsoService.confirmado("ORD2",new BigDecimal("100"),r));
  assertFalse(ReembolsoService.confirmado("ORD1",new BigDecimal("101"),r));
 }
 @Test void unaSolicitudPendienteNoEsUnReembolsoConfirmado()throws Exception{var r=new ObjectMapper().readTree("""
 {"id":"ORD1","status":"processed","status_detail":"refunded","transactions":{"refunds":[{"status":"processing","amount":"100"}]}}
 """);assertFalse(ReembolsoService.confirmado("ORD1",new BigDecimal("100"),r));}
}
