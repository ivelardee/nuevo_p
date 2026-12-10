package com.example.acceso.service;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Service
public class RegistroClienteService {
 @org.springframework.beans.factory.annotation.Autowired private AuditoriaService auditoria;
 private final ClienteRepository clientes; private final UsuarioRepository usuarios;
 private final PerfilRepository perfiles; private final BCryptPasswordEncoder encoder;
 public RegistroClienteService(ClienteRepository c,UsuarioRepository u,PerfilRepository p,BCryptPasswordEncoder e){clientes=c;usuarios=u;perfiles=p;encoder=e;}
 @Transactional
 public void registrar(String nombre,String documento,String correo,String celular,String direccion,String clave){
  String doc=documento==null?"":documento.trim();
  String email=correo==null?"":correo.trim().toLowerCase(java.util.Locale.ROOT);
  String persona=nombre==null?"":nombre.trim().replaceAll("\\s+"," ");
  if(!doc.matches("[0-9]{8}|[0-9]{11}"))throw new IllegalArgumentException("Ingresa DNI de 8 digitos o RUC de 11 digitos.");
  if(!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))throw new IllegalArgumentException("Ingresa un correo valido.");
  if(persona.length()<3 || persona.length()>120)throw new IllegalArgumentException("El nombre debe tener entre 3 y 120 caracteres.");
  if(clave==null || clave.trim().length()<4)throw new IllegalArgumentException("La clave debe tener al menos 4 caracteres.");
  String telefono=celular==null||celular.isBlank()?null:celular.trim();
  if(telefono!=null&&!telefono.matches("9[0-9]{8}"))throw new IllegalArgumentException("El celular debe tener 9 digitos y empezar con 9.");
  if(direccion!=null&&direccion.length()>250)throw new IllegalArgumentException("La direccion admite hasta 250 caracteres.");
  if(clientes.findByDocumento(doc).isPresent())throw new IllegalArgumentException("El documento ya esta registrado. Si tienes cuenta, recupera tu acceso; de lo contrario solicita al administrador la vinculacion de tu cuenta.");
  if(usuarios.findByUsuario(email).isPresent()||usuarios.findByCorreo(email).isPresent())throw new IllegalArgumentException("Ya existe una cuenta con ese correo.");
  Perfil perfil=perfiles.findByNombreIgnoreCase("Cliente").orElseGet(()->{var p=new Perfil();p.setNombre("Cliente");p.setActivo(true);p.setEsSuperAdmin(false);return perfiles.save(p);});
  var cliente=new Cliente();cliente.setNombre(persona);cliente.setDocumento(doc);cliente.setCorreo(email);cliente.setCelular(telefono);cliente.setDireccion(direccion==null||direccion.isBlank()?null:direccion.trim());cliente.setEstado(1);
  cliente=clientes.save(cliente);
  var usuario=new Usuario();usuario.setNombre(persona);usuario.setUsuario(email);usuario.setCorreo(email);usuario.setCelular(telefono);usuario.setClave(encoder.encode(clave.trim()));usuario.setPerfil(perfil);usuario.setCliente(cliente);usuario.setActivo(true);usuario.setEstado(1);
  usuarios.saveAndFlush(usuario);
  if(auditoria!=null)auditoria.registrar(usuario,"Cuenta de cliente creada","cliente/"+cliente.getId(),null,AuditoriaService.datos("nombre",persona,"documento",doc));
 }
}
