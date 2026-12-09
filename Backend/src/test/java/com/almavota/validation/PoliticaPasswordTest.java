package com.almavota.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PoliticaPasswordTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"sólo-once", "abcdefghijk"})
    void rechazaNulaVaciaOCortaDeOnceCaracteres(String password) {
        assertThat(PoliticaPassword.cumple(password)).isFalse();
    }

    @Test
    void aceptaExactamenteDoceCaracteres() {
        assertThat(PoliticaPassword.cumple("abcdefghijkl")).isTrue();
    }

    @Test
    void aceptaExactamenteSetentaYDosBytesEnAscii() {
        assertThat(PoliticaPassword.cumple("a".repeat(72))).isTrue();
    }

    @Test
    void rechazaMasDeSetentaYDosBytesEnAscii() {
        assertThat(PoliticaPassword.cumple("a".repeat(73))).isFalse();
    }

    @Test
    void cuentaBytesUtf8YNoSoloCaracteresCercaDelLimite() {
        String treintaysieteEnes = "ñ".repeat(36);
        String treintaysieteEnesMasUno = "ñ".repeat(37);

        assertThat(treintaysieteEnes.getBytes(StandardCharsets.UTF_8)).hasSize(72);
        assertThat(PoliticaPassword.cumple(treintaysieteEnes)).isTrue();
        assertThat(PoliticaPassword.cumple(treintaysieteEnesMasUno)).isFalse();
    }

    @Test
    void contaCaracteresDeCodigoComoUnoSoloAunqueOcupenMasBytes() {
        String doceEmojis = "😀".repeat(12);

        assertThat(doceEmojis.length()).isEqualTo(24);
        assertThat(PoliticaPassword.cumple(doceEmojis)).isTrue();
        assertThat(PoliticaPassword.cumple("😀".repeat(11))).isFalse();
    }

    @ParameterizedTest
    @CsvSource({"12,true", "11,false", "0,false"})
    void respetaElMinimoDeCaracteres(int longitud, boolean esperado) {
        assertThat(PoliticaPassword.cumple("x".repeat(longitud))).isEqualTo(esperado);
    }

    @Test
    void exigirLanzaBadRequestConMensajeClaro() {
        assertThatThrownBy(() -> PoliticaPassword.exigir("corta"))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class)
                .hasMessageContaining(PoliticaPassword.MENSAJE);
    }
}
