// src/main/java/com/example/acceso/service/LogoConfigService.java
package com.example.acceso.service;

import com.example.acceso.model.LogoConfig;
import com.example.acceso.repository.LogoConfigRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;

@Service
public class LogoConfigService {
    @Autowired
    private LogoConfigRepository logoConfigRepository;

    @Value("${file.upload-dir-logo}")
    private String uploadDirLogo;

    public LogoConfig obtenerConfig() {
        LogoConfig config = logoConfigRepository.findAll().stream().findFirst().orElseGet(() -> {
            LogoConfig nuevoConfig = new LogoConfig();
            return logoConfigRepository.save(nuevoConfig);
        });
        return repararRutaSiEsNecesario(config);
    }

    public LogoConfig guardar(LogoConfig config) {
        return logoConfigRepository.save(config);
    }

    public boolean logoDisponible(LogoConfig config) {
        if (config == null || config.getRutaLogo() == null || config.getRutaLogo().isBlank()) {
            return false;
        }
        String nombreArchivo = Paths.get(config.getRutaLogo()).getFileName().toString();
        return Files.exists(Paths.get(uploadDirLogo).toAbsolutePath().normalize().resolve(nombreArchivo));
    }

    private LogoConfig repararRutaSiEsNecesario(LogoConfig config) {
        if (logoDisponible(config)) {
            return config;
        }
        Path logoReciente = buscarLogoMasReciente();
        if (logoReciente == null) {
            return config;
        }
        config.setRutaLogo("/imagenes/logo/" + logoReciente.getFileName().toString());
        return logoConfigRepository.save(config);
    }

    private Path buscarLogoMasReciente() {
        Path uploadPath = Paths.get(uploadDirLogo).toAbsolutePath().normalize();
        if (!Files.exists(uploadPath)) {
            return null;
        }
        try (var archivos = Files.list(uploadPath)) {
            return archivos
                    .filter(Files::isRegularFile)
                    .max(Comparator.comparingLong(this::lastModified))
                    .orElse(null);
        } catch (IOException e) {
            return null;
        }
    }

    private long lastModified(Path path) {
        try {
            return Files.getLastModifiedTime(path).toMillis();
        } catch (IOException e) {
            return 0L;
        }
    }
}
