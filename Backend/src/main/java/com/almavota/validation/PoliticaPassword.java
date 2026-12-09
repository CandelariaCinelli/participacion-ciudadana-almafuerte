package com.almavota.validation;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

/** Regla única de contraseña para altas, ediciones y la cuenta inicial del sistema. */
public final class PoliticaPassword {
    public static final int MINIMO_CARACTERES = 12;
    /** BCrypt usa como máximo 72 bytes y rechaza entradas más largas. */
    public static final int MAXIMO_BYTES = 72;
    public static final String MENSAJE =
            "La contraseña debe tener al menos 12 caracteres y no superar 72 bytes en UTF-8.";

    private PoliticaPassword() {
    }

    public static boolean cumple(String password) {
        if (password == null) {
            return false;
        }
        return password.codePointCount(0, password.length()) >= MINIMO_CARACTERES
                && password.getBytes(StandardCharsets.UTF_8).length <= MAXIMO_BYTES;
    }

    /** Responde 400 si la contraseña no cumple la política. */
    public static void exigir(String password) {
        if (!cumple(password)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MENSAJE);
        }
    }
}
