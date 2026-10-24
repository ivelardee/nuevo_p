package com.example.acceso.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class MvcConfig implements WebMvcConfigurer {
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
        registry.addInterceptor(clienteAccessInterceptor);
        registry.addInterceptor(sucursalAccessInterceptor);
    }

    private String[] ubicaciones(String directorio) {
        return new String[] {
                "file:" + directorio
        };
    }
}
