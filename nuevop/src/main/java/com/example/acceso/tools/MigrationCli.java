package com.example.acceso.tools;
import com.example.acceso.AccesoApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
/** Arranca migraciones y validacion, sin servidor HTTP; cierra todos los recursos al terminar. */
public final class MigrationCli {
    public static void main(String[] args) {
        try (var context = new SpringApplicationBuilder(AccesoApplication.class).web(WebApplicationType.NONE).run(args)) {
            System.out.println("Esquema migrado y validado correctamente.");
        }
    }
}
