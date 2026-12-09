package com.almavota.validation;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.regex.Pattern;

/** Regla única de correo electrónico para altas y ediciones de cuentas. */
public final class CorreoElectronico {
    public static final String PATRON = "^[^@\\s]+@[^@\\s.]+(\\.[^@\\s.]+)*\\.[^@\\s.]{2,}$";
    public static final String MENSAJE = "Ingresá un correo electrónico válido, por ejemplo nombre@dominio.com";
    private static final Pattern FORMATO = Pattern.compile(PATRON);

    private CorreoElectronico() {
    }

    public static String normalizar(String correo) {
        return correo == null ? null : correo.trim().toLowerCase(Locale.ROOT);
    }

    /** Devuelve el correo normalizado o responde 400 si el formato no es válido. */
    public static String validar(String correo) {
        String normalizado = normalizar(correo);
        if (normalizado == null || normalizado.length() > 254 || !FORMATO.matcher(normalizado).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MENSAJE);
        }
        return normalizado;
    }
}
