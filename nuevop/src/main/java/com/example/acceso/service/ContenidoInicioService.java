package com.example.acceso.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

@Service
public class ContenidoInicioService {
    public record Video(String id, String titulo, String descripcion, String archivo) {}
    public record Contenido(String empresa, List<Video> videos, Map<String, String> textos) {
        public Contenido {
            videos = videos == null ? List.of() : List.copyOf(videos);
            textos = textos == null ? Map.of() : Map.copyOf(textos);
        }
        public Contenido(String empresa, List<Video> videos) { this(empresa, videos, Map.of()); }
    }
    public record CampoTexto(String clave, String etiqueta, String valorPredeterminado, int maximo, boolean multilinea, String tipo) {}
    public record GrupoTexto(String id, String titulo, String descripcion, List<CampoTexto> campos) {}
    private final List<GrupoTexto> grupos;
    private final Map<String, CampoTexto> campos = new LinkedHashMap<>();
    private final Path directorio;
    private final ObjectMapper mapper;
    public ContenidoInicioService(ObjectMapper mapper, @Value("${file.home-dir:contenido-inicio}") String ruta) {
        this.mapper = mapper;
        this.directorio = Path.of(ruta).toAbsolutePath().normalize();
        try (var stream = new org.springframework.core.io.ClassPathResource("contenido-inicio-campos.json").getInputStream()) {
            grupos = List.copyOf(mapper.readValue(stream, new com.fasterxml.jackson.core.type.TypeReference<List<GrupoTexto>>() {}));
            grupos.forEach(grupo -> grupo.campos().forEach(campo -> campos.put(campo.clave(), campo)));
        } catch (IOException error) { throw new java.io.UncheckedIOException("No se pudo cargar el editor de la portada.", error); }
    }
    public synchronized Contenido leer() throws IOException {
        Path archivo = directorio.resolve("contenido.json");
        Contenido contenido = Files.exists(archivo) ? mapper.readValue(archivo.toFile(), Contenido.class)
            : new Contenido("En Natural Time acercamos los productos naturales a tu día a día. Explora nuestra selección y encuentra información para tomar decisiones conscientes sobre tu bienestar.", List.of());
        Map<String, String> textos = new LinkedHashMap<>();
        campos.forEach((clave, campo) -> textos.put(clave, campo.valorPredeterminado()));
        contenido.textos().forEach((clave, valor) -> { if (campos.containsKey(clave)) textos.put(clave, valor); });
        return new Contenido(contenido.empresa(), contenido.videos(), textos);
    }
    private void guardar(Contenido contenido) throws IOException {
        Files.createDirectories(directorio);
        Path temporal = Files.createTempFile(directorio, "contenido-", ".tmp");
        try {
            mapper.writeValue(temporal.toFile(), contenido);
            Files.move(temporal, directorio.resolve("contenido.json"), StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(temporal); }
    }
    public synchronized void empresa(String texto) throws IOException {
        if (texto == null || texto.isBlank() || texto.length() > 2000) throw new IllegalArgumentException("Escribe una presentación de entre 1 y 2000 caracteres.");
        Contenido actual = leer();
        guardar(new Contenido(texto.trim(), actual.videos(), actual.textos()));
    }
    public List<GrupoTexto> gruposTextos() { return grupos; }

    public synchronized void textos(Map<String, String> cambios) throws IOException {
        Contenido actual = leer();
        Map<String, String> textos = new LinkedHashMap<>(actual.textos());
        for (var cambio : cambios.entrySet()) {
            CampoTexto campo = campos.get(cambio.getKey());
            if (campo == null) throw new IllegalArgumentException("Campo de la portada no disponible.");
            String valor = cambio.getValue() == null ? "" : cambio.getValue().trim();
            if (valor.length() > campo.maximo()) throw new IllegalArgumentException(campo.etiqueta() + ": máximo " + campo.maximo() + " caracteres.");
            if (campo.clave().startsWith("nav") && valor.isBlank()) throw new IllegalArgumentException("Los nombres del menú no pueden estar vacíos.");
            if ("url".equals(campo.tipo()) && !valor.isEmpty()) {
                try {
                    var url = java.net.URI.create(valor);
                    if (!("https".equalsIgnoreCase(url.getScheme()) || "http".equalsIgnoreCase(url.getScheme())) || url.getHost() == null)
                        throw new IllegalArgumentException();
                } catch (IllegalArgumentException error) { throw new IllegalArgumentException(campo.etiqueta() + ": usa una dirección completa con https:// o http://."); }
            }
            textos.put(cambio.getKey(), valor);
        }
        guardar(new Contenido(actual.empresa(), actual.videos(), textos));
    }

    public synchronized void editarVideo(String id, String titulo, String descripcion) throws IOException {
        if (titulo == null || titulo.isBlank() || titulo.length() > 120 || descripcion == null || descripcion.length() > 1000)
            throw new IllegalArgumentException("Revisa el título (máximo 120 caracteres) y la descripción (máximo 1000).");
        Contenido actual = leer();
        if (actual.videos().stream().noneMatch(video -> video.id().equals(id))) throw new IllegalArgumentException("Video no encontrado.");
        List<Video> videos = actual.videos().stream().map(video -> video.id().equals(id)
            ? new Video(video.id(), titulo.trim(), descripcion.trim(), video.archivo()) : video).toList();
        guardar(new Contenido(actual.empresa(), videos, actual.textos()));
    }

    public synchronized void subir(String titulo, String descripcion, MultipartFile archivo) throws IOException {
        if (titulo == null || titulo.isBlank() || titulo.length() > 120 || descripcion.length() > 1000)
            throw new IllegalArgumentException("Revisa el título (máximo 120 caracteres) y la descripción (máximo 1000).");
        if (archivo.isEmpty() || archivo.getSize() > 30L * 1024 * 1024) throw new IllegalArgumentException("Selecciona un video de hasta 30 MB.");
        byte[] cabecera;
        try (var stream = archivo.getInputStream()) { cabecera = stream.readNBytes(12); }
        boolean mp4 = cabecera.length >= 12 && cabecera[4] == 'f' && cabecera[5] == 't' && cabecera[6] == 'y' && cabecera[7] == 'p';
        boolean webm = cabecera.length >= 4 && cabecera[0] == 0x1a && (cabecera[1] & 255) == 0x45 && (cabecera[2] & 255) == 0xdf && (cabecera[3] & 255) == 0xa3;
        String tipo = archivo.getContentType();
        if (!(mp4 && "video/mp4".equals(tipo)) && !(webm && "video/webm".equals(tipo))) throw new IllegalArgumentException("Usa un archivo de video MP4 o WebM válido.");
        Contenido actual = leer();
        if (actual.videos().size() >= 24) throw new IllegalArgumentException("Puedes publicar hasta 24 videos. Elimina uno antes de continuar.");
        String id = UUID.randomUUID().toString();
        String nombre = id + (mp4 ? ".mp4" : ".webm");
        Files.createDirectories(directorio);
        Path destino = directorio.resolve(nombre);
        archivo.transferTo(destino);
        try {
            List<Video> videos = new ArrayList<>(actual.videos());
            videos.addFirst(new Video(id, titulo.trim(), descripcion.trim(), nombre));
            guardar(new Contenido(actual.empresa(), videos, actual.textos()));
        } catch (IOException e) { Files.deleteIfExists(destino); throw e; }
    }
    public synchronized void eliminar(String id) throws IOException {
        Contenido actual = leer();
        Video video = actual.videos().stream().filter(v -> v.id().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException("Video no encontrado."));
        guardar(new Contenido(actual.empresa(), actual.videos().stream().filter(v -> !v.id().equals(id)).toList(), actual.textos()));
        Files.deleteIfExists(directorio.resolve(video.archivo()));
    }
    public Path archivo(String nombre) throws IOException {
        if (!nombre.matches("[a-f0-9-]{36}\\.(mp4|webm)") || leer().videos().stream().noneMatch(v -> v.archivo().equals(nombre))) return null;
        Path ruta = directorio.resolve(nombre);
        return Files.isRegularFile(ruta) ? ruta : null;
    }
}
