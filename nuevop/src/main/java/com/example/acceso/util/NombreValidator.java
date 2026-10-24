package com.example.acceso.util;

import java.util.regex.Pattern;

public final class NombreValidator {

    private static final Pattern NOMBRE_PATTERN = Pattern.compile("^[\\p{L}\\p{N}]+(?: [\\p{L}\\p{N}]+)*$");
    private static final Pattern USUARIO_PATTERN = Pattern.compile("^[\\p{L}\\p{N}]+$");

    private NombreValidator() {
    }

    public static String validarNombre(String valor, String campo) {
        return validarNombre(valor, campo, 120);
    }

    public static String validarNombre(String valor, String campo, int longitudMaxima) {
        String normalizado = normalizar(valor);
        if (normalizado == null || normalizado.isBlank()) {
            throw new IllegalArgumentException("El " + campo + " es obligatorio.");
        }
        if (normalizado.length() > longitudMaxima) {
            throw new IllegalArgumentException(
                    "El " + campo + " no puede superar los " + longitudMaxima + " caracteres.");
        }
        if (!NOMBRE_PATTERN.matcher(normalizado).matches()) {
            throw new IllegalArgumentException(
                    "El " + campo + " solo puede contener letras, numeros y espacios.");
        }
        return normalizado;
    }

    public static String validarUsuario(String valor) {
        String normalizado = normalizar(valor);
        if (normalizado == null || normalizado.isBlank()) {
            throw new IllegalArgumentException("El nombre de usuario es obligatorio.");
        }
        if (normalizado.length() > 50) {
            throw new IllegalArgumentException("El nombre de usuario no puede superar los 50 caracteres.");
        }
        if (!USUARIO_PATTERN.matcher(normalizado).matches()) {
            throw new IllegalArgumentException(
                    "El nombre de usuario solo puede contener letras y numeros, sin espacios.");
        }
        return normalizado;
    }

    private static String normalizar(String valor) {
        return valor == null ? null : valor.trim().replaceAll("\\s+", " ");
    }
}
