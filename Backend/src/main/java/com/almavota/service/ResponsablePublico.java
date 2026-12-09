package com.almavota.service;

import com.almavota.entity.Usuario;
import com.almavota.enums.TipoRol;

/**
 * Etiqueta pública del autor de una acción. Solo se nombra a administradores; los datos de ciudadanos
 * no se publican. La trazabilidad completa se conserva en la base de datos para uso administrativo.
 */
final class ResponsablePublico {
    static final String ETIQUETA_CIUDADANIA = "Ciudadanía";

    private ResponsablePublico() {
    }

    static String etiqueta(Usuario usuario) {
        if (usuario == null) {
            return null;
        }
        return usuario.getRol() == TipoRol.ADMINISTRADOR ? usuario.getNombre() : ETIQUETA_CIUDADANIA;
    }
}
