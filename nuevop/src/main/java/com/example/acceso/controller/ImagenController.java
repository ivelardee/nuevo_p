package com.example.acceso.controller;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@RestController
public class ImagenController {

    @GetMapping("/imagenes/{carpeta}/{archivo:.+}")
    public ResponseEntity<Resource> obtenerImagen(@PathVariable String carpeta,
                                                  @PathVariable String archivo) throws MalformedURLException {
        return responder("imagenes/" + carpeta + "/" + archivo);
    }

    @GetMapping("/imagenes/{carpeta}/{subcarpeta}/{archivo:.+}")
    public ResponseEntity<Resource> obtenerImagenSubcarpeta(@PathVariable String carpeta,
                                                            @PathVariable String subcarpeta,
                                                            @PathVariable String archivo) throws MalformedURLException {
        return responder("imagenes/" + carpeta + "/" + subcarpeta + "/" + archivo);
    }

    private ResponseEntity<Resource> responder(String rutaRelativa) throws MalformedURLException {
        Path archivo = buscarArchivo(rutaRelativa);
        if (archivo == null) {
            return ResponseEntity.notFound().build();
        }

        Resource recurso = new UrlResource(archivo.toUri());
        return ResponseEntity.ok()
                .contentType(tipoContenido(archivo))
                .body(recurso);
    }

    private Path buscarArchivo(String rutaRelativa) {
        Path rutaActual = Paths.get(rutaRelativa).toAbsolutePath().normalize();
        if (Files.exists(rutaActual) && Files.isRegularFile(rutaActual)) {
            return rutaActual;
        }

        return null;
    }

    private MediaType tipoContenido(Path archivo) {
        try {
            String contentType = Files.probeContentType(archivo);
            if (contentType != null) {
                return MediaType.parseMediaType(contentType);
            }
        } catch (Exception ignored) {
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }
}
