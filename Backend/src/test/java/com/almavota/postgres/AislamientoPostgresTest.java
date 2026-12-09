package com.almavota.postgres;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Verifica la guarda de aislamiento sin Docker: cada desviación debe bloquear el arranque. */
class AislamientoPostgresTest {

    private static final String URL = "jdbc:postgresql://localhost:55555/prueba_x";
    private static final String USUARIO = "prueba_almavota";
    private static final String PASSWORD = "clave-ficticia";
    private static final Path TEMP = Path.of(System.getProperty("java.io.tmpdir"), "almavota-pg-test");
    private static final String URL_PUSH = "http://127.0.0.1:9";
    private static final AislamientoPostgres.Esperado ESPERADO =
            new AislamientoPostgres.Esperado(URL, USUARIO, PASSWORD, TEMP, URL_PUSH);

    @Test
    void aceptaUnaConfiguracionQueCorrespondeSoloAlContenedor() {
        assertThatCode(() -> AislamientoPostgres.verificar(entornoValido(), ESPERADO)).doesNotThrowAnyException();
    }

    @Test
    void rechazaDataSourceApuntandoAOtraBaseDeDatos() {
        MockEnvironment entorno = entornoValido();
        entorno.setProperty("spring.datasource.url", "jdbc:postgresql://localhost:5432/almavota_v2");
        assertRechazo(entorno, "spring.datasource.url");
    }

    @Test
    void rechazaSobrescrituraExternaDeCredenciales() {
        MockEnvironment entorno = entornoValido();
        entorno.setProperty("spring.datasource.username", "almavota");
        assertRechazo(entorno, "spring.datasource.username");
    }

    @Test
    void rechazaFlywayConUnaUrlDistinta() {
        MockEnvironment entorno = entornoValido();
        entorno.setProperty("spring.flyway.url", "jdbc:postgresql://produccion.example:5432/almavota");
        assertRechazo(entorno, "spring.flyway.url");
    }

    @Test
    void rechazaFlywayCleanHabilitado() {
        MockEnvironment entorno = entornoValido();
        entorno.setProperty("spring.flyway.clean-disabled", "false");
        assertRechazo(entorno, "spring.flyway.clean-disabled");
    }

    @Test
    void rechazaHibernateConDdlNoValidador() {
        MockEnvironment entorno = entornoValido();
        entorno.setProperty("spring.jpa.hibernate.ddl-auto", "create-drop");
        assertRechazo(entorno, "spring.jpa.hibernate.ddl-auto");
    }

    @Test
    void rechazaAdjuntosFueraDelDirectorioTemporalDeLaPrueba() {
        MockEnvironment entorno = entornoValido();
        entorno.setProperty("almavota.adjuntos.directorio", "C:/datos/adjuntos-reales");
        assertRechazo(entorno, "almavota.adjuntos.directorio");
    }

    @Test
    void rechazaNotificacionesPushHaciaServicioExterno() {
        MockEnvironment entorno = entornoValido();
        entorno.setProperty("almavota.push.expo.url", "https://exp.host");
        assertRechazo(entorno, "almavota.push.expo.url");
    }

    @Test
    void mensajeDeRechazoIndicaLaClaveSinRevelarCredenciales() {
        MockEnvironment entorno = entornoValido();
        entorno.setProperty("spring.datasource.password", "otra-clave");
        assertRechazo(entorno, "spring.datasource.password");
    }

    private static void assertRechazo(MockEnvironment entorno, String claveEsperada) {
        assertThatThrownBy(() -> AislamientoPostgres.verificar(entorno, ESPERADO))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(claveEsperada)
                .hasMessageNotContaining(PASSWORD);
    }

    private static MockEnvironment entornoValido() {
        return new MockEnvironment()
                .withProperty("spring.datasource.url", URL)
                .withProperty("spring.datasource.username", USUARIO)
                .withProperty("spring.datasource.password", PASSWORD)
                .withProperty("spring.flyway.enabled", "true")
                .withProperty("spring.flyway.locations", "classpath:db/migration")
                .withProperty("spring.flyway.clean-disabled", "true")
                .withProperty("spring.jpa.hibernate.ddl-auto", "validate")
                .withProperty("almavota.uploads.directorio", TEMP.resolve("uploads").toString())
                .withProperty("almavota.adjuntos.directorio", TEMP.resolve("adjuntos").toString())
                .withProperty("almavota.push.expo.url", URL_PUSH);
    }
}
