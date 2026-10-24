package com.example.acceso.config;

import com.example.acceso.model.Opcion;
import com.example.acceso.model.Perfil;
import com.example.acceso.model.Permiso;
import com.example.acceso.model.SerieComprobante;
import com.example.acceso.model.Usuario;
import com.example.acceso.repository.OpcioRepository;
import com.example.acceso.repository.PerfilRepository;
import com.example.acceso.repository.PermisoRepository;
import com.example.acceso.repository.SerieComprobanteRepository;
import com.example.acceso.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration
public class DataInitializer {
    private static final String ADMIN_CORREO = "irwinvelarde14@gmail.com";

    @Bean
    public CommandLineRunner inicializarDatos(
            PerfilRepository perfilRepo,
            UsuarioRepository usuarioRepo,
            OpcioRepository opcionRepo,
            PermisoRepository permisoRepo,
            BCryptPasswordEncoder passwordEncoder,
            @Value("${app.admin.initial-password:}") String initialAdminPassword) {

        return args -> {
            try {
                String[] modulos = {
                        "Dashboard",
                        "Gestión de Usuarios",
                        "Gestión de Clientes",
                        "Gestión de Productos",
                        "Gestión de Categorías",
                        "Nueva Venta",
                        "Historial de Ventas",
                        "Cotizaciones",
                        "Pedidos",
                        "Verificacion de Pagos",
                        "Gestión de Perfiles",
                        "Gestión Slider y Logo",
                        "Gestion de Proveedores",
                        "Descuentos y Promociones"
                };

                for (String nombreModulo : modulos) {
                    boolean exists = opcionRepo.findAll()
                            .stream()
                            .anyMatch(o -> nombreModulo.equals(o.getNombre()));

                    if (!exists) {
                        Opcion opcion = new Opcion();
                        opcion.setNombre(nombreModulo);
                        opcionRepo.save(opcion);
                    }
                }

                Perfil perfilAdmin = perfilRepo.findAll()
                        .stream()
                        .filter(p -> "Administrador".equals(p.getNombre()))
                        .findFirst()
                        .orElse(null);

                if (perfilAdmin == null) {
                    Perfil nuevoPerfilAdmin = new Perfil();
                    nuevoPerfilAdmin.setNombre("Administrador");
                    nuevoPerfilAdmin.setEsSuperAdmin(true);
                    perfilAdmin = perfilRepo.save(nuevoPerfilAdmin);
                    System.out.println("Perfil Administrador creado (protegido)");
                } else if (perfilAdmin.getEsSuperAdmin() == null || !perfilAdmin.getEsSuperAdmin()) {
                    perfilAdmin.setEsSuperAdmin(true);
                    perfilRepo.save(perfilAdmin);
                    System.out.println("Perfil Administrador actualizado como protegido");
                }

                final Perfil perfilParaPermiso = perfilAdmin;

                for (Opcion opcion : opcionRepo.findAll()) {
                    Permiso permiso = permisoRepo
                            .findByPerfilAndOpcion(perfilParaPermiso, opcion)
                            .orElseGet(() -> {
                                Permiso nuevo = new Permiso();
                                nuevo.setPerfil(perfilParaPermiso);
                                nuevo.setOpcion(opcion);
                                return nuevo;
                            });

                    permiso.setPuedeVer(true);
                    permiso.setPuedeCrear(true);
                    permiso.setPuedeEditar(true);
                    permiso.setPuedeEliminar(true);

                    permisoRepo.save(permiso);
                }

                copiarPermisosCotizaciones(perfilRepo, opcionRepo, permisoRepo);
                inicializarAdmin(usuarioRepo, passwordEncoder, initialAdminPassword, perfilAdmin);
            } catch (Exception e) {
                System.err.println("Error al inicializar datos: " + e.getMessage());
                e.printStackTrace();
            }
        };
    }

    @Bean
    public CommandLineRunner inicializarSeriesComprobante(SerieComprobanteRepository serieRepo) {
        return args -> {
            try {
                if (serieRepo.findByNombreIgnoreCase("Nota de Venta").isEmpty()) {
                    SerieComprobante notaVenta = new SerieComprobante();
                    notaVenta.setNombre("Nota de Venta");
                    notaVenta.setCodigo("NV");
                    notaVenta.setCorrelativoActual(0);
                    notaVenta.setActivo(true);
                    serieRepo.save(notaVenta);
                    System.out.println("Serie Nota de Venta inicializada correctamente");
                }
            } catch (Exception e) {
                System.err.println("Error al inicializar series de comprobante: " + e.getMessage());
                e.printStackTrace();
            }
        };
    }

    private void copiarPermisosCotizaciones(PerfilRepository perfilRepo,
                                            OpcioRepository opcionRepo,
                                            PermisoRepository permisoRepo) {
        Opcion opcionNuevaVenta = opcionRepo.findByNombre("Nueva Venta").orElse(null);
        Opcion opcionCotizaciones = opcionRepo.findByNombre("Cotizaciones").orElse(null);
        if (opcionNuevaVenta == null || opcionCotizaciones == null) {
            return;
        }

        for (Perfil perfil : perfilRepo.findAll()) {
            Permiso permisoVenta = permisoRepo.findByPerfilAndOpcion(perfil, opcionNuevaVenta).orElse(null);
            if (permisoVenta == null || permisoRepo.findByPerfilAndOpcion(perfil, opcionCotizaciones).isPresent()) {
                continue;
            }
            Permiso permisoCotizacion = new Permiso();
            permisoCotizacion.setPerfil(perfil);
            permisoCotizacion.setOpcion(opcionCotizaciones);
            permisoCotizacion.setPuedeVer(permisoVenta.isPuedeVer());
            permisoCotizacion.setPuedeCrear(permisoVenta.isPuedeCrear());
            permisoCotizacion.setPuedeEditar(permisoVenta.isPuedeEditar());
            permisoCotizacion.setPuedeEliminar(permisoVenta.isPuedeEliminar());
            permisoRepo.save(permisoCotizacion);
        }
    }

    private void inicializarAdmin(UsuarioRepository usuarioRepo,
                                  BCryptPasswordEncoder passwordEncoder,
                                  String initialAdminPassword,
                                  Perfil perfilAdmin) {
        if (usuarioRepo.findByUsuario("admin").isEmpty()) {
            if (initialAdminPassword == null || initialAdminPassword.isBlank()) {
                System.err.println("No se creo el usuario admin inicial porque app.admin.initial-password no esta configurado.");
                return;
            }

            Usuario usuarioAdmin = new Usuario();
            usuarioAdmin.setNombre("Administrador del Sistema");
            usuarioAdmin.setUsuario("admin");
            usuarioAdmin.setCorreo(ADMIN_CORREO);
            usuarioAdmin.setClave(passwordEncoder.encode(initialAdminPassword));
            usuarioAdmin.setPerfil(perfilAdmin);
            usuarioAdmin.setEsSuperAdmin(true);

            usuarioRepo.save(usuarioAdmin);
            System.out.println("Usuario administrador creado: admin (protegido)");
            return;
        }

        Usuario adminExistente = usuarioRepo.findByUsuario("admin").get();
        boolean adminActualizado = false;
        if (adminExistente.getEsSuperAdmin() == null || !adminExistente.getEsSuperAdmin()) {
            adminExistente.setEsSuperAdmin(true);
            adminActualizado = true;
        }
        if (!ADMIN_CORREO.equalsIgnoreCase(adminExistente.getCorreo())) {
            adminExistente.setCorreo(ADMIN_CORREO);
            adminActualizado = true;
        }
        if (adminActualizado) {
            usuarioRepo.save(adminExistente);
            System.out.println("Usuario admin actualizado como super admin");
        }
    }
}
