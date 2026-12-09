package com.almavota.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Límite de 20 caracteres del documento: coincide con VARCHAR(20) de la columna ciudadano.dni. */
class RegistroRequestDTODniTest {

    private static Validator validador;

    @BeforeAll
    static void crearValidador() {
        validador = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void dniDeVeinteCaracteresEsAdmitido() {
        assertThat(erroresDeDni("a".repeat(20))).isEmpty();
    }

    @Test
    void dniDeVeintiunCaracteresEsRechazado() {
        assertThat(erroresDeDni("a".repeat(21))).contains("El documento es demasiado largo.");
    }

    @Test
    void dniVacioEsRechazado() {
        assertThat(erroresDeDni("   ")).isNotEmpty();
    }

    private static Set<String> erroresDeDni(String dni) {
        RegistroRequestDTO solicitud = new RegistroRequestDTO();
        solicitud.setNombre("Ciudadana de prueba");
        solicitud.setDni(dni);
        solicitud.setEmail("ciudadana@example.test");
        solicitud.setPassword("clave-segura-12");
        return validador.validate(solicitud).stream()
                .filter(violacion -> "dni".equals(violacion.getPropertyPath().toString()))
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.toSet());
    }
}
