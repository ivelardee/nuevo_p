package com.example.acceso.service;

import com.example.acceso.model.Usuario;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Conserva la foto anterior hasta confirmar la transaccion y limpia archivos nuevos al revertirla. */
@Service
public class UsuarioImagenService {
    private final UsuarioService usuarios;
    private final Path raiz;
    public UsuarioImagenService(UsuarioService usuarios,@Value("${file.upload-dir-usuarios}") String directorio){this.usuarios=usuarios;raiz=Path.of(directorio).toAbsolutePath().normalize();}
    @Transactional
    public Usuario guardar(Usuario formulario,String fotoBase64) {
        byte[] imagen=validarImagen(fotoBase64);
        Usuario anterior=formulario.getId()==null?null:usuarios.buscarPorId(formulario.getId());
        String fotoAnterior=anterior==null?null:anterior.getFoto();
        formulario.setFoto(fotoAnterior);
        Usuario guardado=usuarios.guardarUsuario(formulario);
        if(imagen==null)return guardado;
        Path carpeta=raiz.resolve("ID_"+guardado.getId()).normalize();
        if(!carpeta.startsWith(raiz))throw new IllegalArgumentException("Directorio de imagen invalido.");
        String nombre="usuario_"+UUID.randomUUID()+".png";
        Path nueva=carpeta.resolve(nombre);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){
            @Override public void afterCommit(){
                if(fotoAnterior!=null){Path antigua=carpeta.resolve(fotoAnterior).normalize();if(antigua.startsWith(carpeta)&&!antigua.equals(nueva))limpiar(antigua);}
            }
            @Override public void afterCompletion(int estado){if(estado!=STATUS_COMMITTED)limpiar(nueva);}
        });
        try{Files.createDirectories(carpeta);Files.write(nueva,imagen,StandardOpenOption.CREATE_NEW);}
        catch(IOException e){throw new IllegalArgumentException("No se pudo guardar la foto. Se conserva la imagen anterior.",e);}
        guardado.setFoto(nombre);
        return guardado;
    }
    private byte[] validarImagen(String valor){
        if(valor==null||valor.isBlank())return null;
        if(valor.length()>7_000_000||!valor.matches("(?s)^data:image/(png|jpeg);base64,.*"))throw new IllegalArgumentException("La foto debe ser PNG o JPEG y no superar 5 MB.");
        try{
            byte[] bytes=Base64.getDecoder().decode(valor.substring(valor.indexOf(',')+1));
            if(bytes.length>5*1024*1024)throw new IllegalArgumentException("La foto no puede superar 5 MB.");
            try(var entrada=ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))){
                var lectores=ImageIO.getImageReaders(entrada);
                if(!lectores.hasNext())throw new IllegalArgumentException("El archivo no contiene una imagen valida.");
                var lector=lectores.next();
                try{
                    lector.setInput(entrada,true,true);
                    int ancho=lector.getWidth(0),alto=lector.getHeight(0);
                    if(ancho<1||alto<1||ancho>8000||alto>8000||(long)ancho*alto>20_000_000)throw new IllegalArgumentException("Las dimensiones de la foto son demasiado grandes.");
                    var imagen=lector.read(0);var salida=new ByteArrayOutputStream();
                    if(imagen==null||!ImageIO.write(imagen,"png",salida)||salida.size()>5*1024*1024)throw new IllegalArgumentException("La foto no es valida o supera 5 MB.");
                    return salida.toByteArray();
                }finally{lector.dispose();}
            }
        }catch(IOException|IllegalArgumentException e){throw new IllegalArgumentException("No se pudo validar la foto. Utiliza una imagen PNG o JPEG de hasta 5 MB.",e);}
    }
    private void limpiar(Path archivo){
        try{Files.deleteIfExists(archivo);}
        catch(IOException e){org.slf4j.LoggerFactory.getLogger(getClass()).warn("No se pudo limpiar un archivo de foto; revisar el almacenamiento de usuarios.");}
    }
}
