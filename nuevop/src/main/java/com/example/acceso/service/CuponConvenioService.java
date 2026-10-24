package com.example.acceso.service;
import com.example.acceso.model.CuponConvenio;
import com.example.acceso.repository.CuponConvenioRepository;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.*;
@Service
public class CuponConvenioService {
 private final CuponConvenioRepository repo;
 public CuponConvenioService(CuponConvenioRepository repo){this.repo=repo;}
 public CuponConvenio validar(String codigo, Collection<Long> productos){
  if(codigo==null||codigo.isBlank()) return null;
  CuponConvenio c=repo.findByCodigoIgnoreCase(codigo.trim()).orElseThrow(()->new IllegalArgumentException("Cupón no encontrado"));
  LocalDate hoy=LocalDate.now(); if(!Boolean.TRUE.equals(c.getActivo())||hoy.isBefore(c.getFechaInicio())||hoy.isAfter(c.getFechaFin())) throw new IllegalArgumentException("El cupón no está vigente");
  if(c.getUsosMaximos()!=null&&c.getUsosActuales()>=c.getUsosMaximos()) throw new IllegalArgumentException("El cupón ya alcanzó su límite de usos");
  Set<String> permitidos=new HashSet<>(Arrays.asList(c.getProductosIds().split(",")));
  if(productos.stream().anyMatch(id->!permitidos.contains(String.valueOf(id)))) throw new IllegalArgumentException("El cupón no aplica a todos los productos de la venta");
  return c;
 }
 public List<CuponConvenio> listar(){return repo.findAll(org.springframework.data.domain.Sort.by("codigo"));}
 public void guardar(CuponConvenio c){ if(c.getCodigo()==null||c.getCodigo().isBlank()) throw new IllegalArgumentException("El código es obligatorio"); if(c.getFechaInicio()==null||c.getFechaFin()==null||c.getFechaFin().isBefore(c.getFechaInicio())) throw new IllegalArgumentException("La vigencia del cupón no es válida"); if(c.getPorcentaje()==null||c.getPorcentaje()<=0||c.getPorcentaje()>100) throw new IllegalArgumentException("El descuento debe estar entre 0 y 100"); c.setCodigo(c.getCodigo().trim().toUpperCase()); repo.save(c); }
 public void cambiarEstado(Long id){CuponConvenio c=repo.findById(id).orElseThrow(); c.setActivo(!Boolean.TRUE.equals(c.getActivo())); repo.save(c);}
 public void registrarUso(CuponConvenio c){c.setUsosActuales(c.getUsosActuales()+1);repo.save(c);}
}
