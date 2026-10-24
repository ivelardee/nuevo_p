package com.example.acceso.util;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import java.util.zip.*;
import java.io.*;
import javax.xml.parsers.DocumentBuilderFactory;
class ExcelSimpleTest {
 @Test void exportaZipXmlValidoConNumerosYTextoSinFormulas() throws Exception {
  byte[] bytes=ExcelSimple.crear(List.of(Arrays.asList("=1+1","A&B<",null,12.5)));
  int entries=0;String sheet="";
  try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(bytes))) { ZipEntry e;while((e=zip.getNextEntry())!=null) {byte[] xml=zip.readAllBytes();DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new ByteArrayInputStream(xml));if(e.getName().endsWith("sheet1.xml")) sheet=new String(xml,java.nio.charset.StandardCharsets.UTF_8);entries++;} }
  assertEquals(5,entries);assertTrue(sheet.contains("<v>12.5</v>"));assertTrue(sheet.contains("A&amp;B&lt;"));assertFalse(sheet.contains("<f>"));assertTrue(sheet.contains("=1+1"));
 }
}
