package com.example.acceso.service;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.util.*;

@Service
public class TrabajadorService {
 private final UsuarioRepository usuarios;
 private final PerfilRepository perfiles;
 private final BCryptPasswordEncoder encoder;
 public TrabajadorService(UsuarioRepository usuarios, PerfilRepository perfiles, BCryptPasswordEncoder encoder) {
  this.usuarios=usuarios; this.perfiles=perfiles; this.encoder=encoder;
 }
 public static boolean esPersonal(Usuario u) {
  return !Boolean.TRUE.equals(u.getCuentaSucursal()) && u.getCliente()==null
   && (Boolean.TRUE.equals(u.getTrabajador()) || (u.getPerfil()!=null && "Vendedor".equalsIgnoreCase(u.getPerfil().getNombre())));
 }
 public List<Usuario> listar() {
  return usuarios.findAll().stream().filter(TrabajadorService::esPersonal)
   .filter(u->!Integer.valueOf(2).equals(u.getEstado()))
   .sorted(Comparator.comparing(Usuario::getNombre,Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))).toList();
 }
 @Transactional
 public void guardar(Long id, String nombre, String dni) {
  String n=nombre==null?"":nombre.trim().replaceAll("\\s+"," ");
  String documento=dni==null?"":dni.trim();
  if(n.length()<3 || n.length()>120) throw new IllegalArgumentException("El nombre debe tener entre 3 y 120 caracteres");
  if(!documento.matches("[0-9]{8}")) throw new IllegalArgumentException("El DNI debe tener exactamente 8 dígitos");
  if(usuarios.findByDniTrabajador(documento).filter(u->!Objects.equals(id,u.getId())).isPresent())
   throw new IllegalArgumentException("Este DNI ya está registrado en otro trabajador");
  Usuario u;
  if(id==null) {
   u=new Usuario();u.setTrabajador(true);u.setActivo(true);u.setEstado(1);
   u.setUsuario("personal_"+UUID.randomUUID());u.setClave(encoder.encode(UUID.randomUUID().toString()));
   u.setPerfil(perfiles.findByNombreIgnoreCase("Personal sin acceso").orElseGet(()->{
    Perfil p=new Perfil();p.setNombre("Personal sin acceso");return perfiles.save(p);
   }));
  } else {
   u=usuarios.findById(id).filter(TrabajadorService::esPersonal)
    .filter(t->!Integer.valueOf(2).equals(t.getEstado()))
    .orElseThrow(()->new IllegalArgumentException("Trabajador no encontrado"));
  }
  u.setNombre(n);u.setDniTrabajador(documento);usuarios.save(u);
 }
}
