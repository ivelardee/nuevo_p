package com.example.acceso.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class MvcConfig implements WebMvcConfigurer {
    @org.springframework.beans.factory.annotation.Autowired private OperacionSecurityInterceptor operacionSecurity;
    @org.springframework.beans.factory.annotation.Autowired private AuditoriaInterceptor auditoriaInterceptor;
    @org.springframework.beans.factory.annotation.Autowired private PermisosModuloInterceptor permisosModulo;
    @org.springframework.beans.factory.annotation.Autowired private SesionVigenteInterceptor sesionVigente;
    private final ClienteAccessInterceptor clienteAccessInterceptor;
    private final SucursalAccessInterceptor sucursalAccessInterceptor;

    public MvcConfig(ClienteAccessInterceptor clienteAccessInterceptor, SucursalAccessInterceptor sucursalAccessInterceptor) {
        this.sucursalAccessInterceptor = sucursalAccessInterceptor;
        this.clienteAccessInterceptor = clienteAccessInterceptor;
    }

    @Value("${file.upload-dir-usuarios}")
    private String uploadDirUsuarios;

    @Value("${file.upload-dir-productos}")
    private String uploadDirProductos;

    @Value("${file.upload-dir-slider}")
    private String uploadDirSlider;

    @Value("${file.upload-dir-logo}")
    private String uploadDirLogo;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/imagenes/usuarios/**")
                .addResourceLocations(ubicaciones(uploadDirUsuarios));
        
        registry.addResourceHandler("/imagenes/productos/**")
                .addResourceLocations(ubicaciones(uploadDirProductos));

        registry.addResourceHandler("/imagenes/slider/**")
                .addResourceLocations(ubicaciones(uploadDirSlider));

        registry.addResourceHandler("/imagenes/logo/**")
                .addResourceLocations(ubicaciones(uploadDirLogo));
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(sesionVigente);
        registry.addInterceptor(operacionSecurity);
        registry.addInterceptor(clienteAccessInterceptor);
        registry.addInterceptor(sucursalAccessInterceptor);
        registry.addInterceptor(permisosModulo);
        registry.addInterceptor(auditoriaInterceptor);
    }

    private String[] ubicaciones(String directorio) {
        String uri = java.nio.file.Path.of(directorio).toAbsolutePath().normalize().toUri().toString();
        return new String[] { uri.endsWith("/") ? uri : uri + "/" };
    }
}
