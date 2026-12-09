package com.almavota.validation;

import com.almavota.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Regla única de unicidad de correo entre todos los tipos de usuario. */
public final class CorreoDisponible {

    private CorreoDisponible() {
    }

    /** Responde 409 si el correo ya pertenece a otra cuenta. */
    public static void exigir(UsuarioRepository usuarios, String correo, Long idActual) {
        boolean ocupado = usuarios.findByEmail(correo)
                .filter(usuario -> idActual == null || !idActual.equals(usuario.getIdUsuario()))
                .isPresent();
        if (ocupado) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo.");
        }
    }
}
