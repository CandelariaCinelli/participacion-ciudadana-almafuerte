package com.almavota.postgres;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Actualización desde una instalación anterior a V2 con datos sintéticos.
 * Usa una base propia (no la del contexto Spring) para aplicar V1 y luego V2.
 */
@Import(AislamientoPostgres.Configuracion.class)
class MigracionV1ToV2PostgresIT extends PostgresIntegrationTestSupport {

    @Test
    void actualizacionDesdeV1PreservaVotosCreaParticipacionesYConservaElLegado() throws SQLException {
        String base = crearBaseAislada();
        Flyway hastaV1 = flyway(base, MigrationVersion.fromVersion("1"));
        hastaV1.migrate();

        try (Connection conexion = conexion(base)) {
            assertThat(existeTabla(conexion, "participacion_debate")).isFalse();
            insertarDatosSinteticosV1(conexion);
        }

        flyway(base, null).migrate();

        try (Connection conexion = conexion(base)) {
            assertThat(contar(conexion, "SELECT count(*) FROM participacion_debate"))
                    .as("una participación por ciudadano y debate, sin duplicados")
                    .isEqualTo(2);
            assertThat(contar(conexion, "SELECT count(*) FROM voto_debate")).isEqualTo(2);
            assertThat(contar(conexion, "SELECT count(*) FROM voto_debate WHERE voto = 'A_FAVOR'")).isEqualTo(1);
            assertThat(contar(conexion, "SELECT count(*) FROM voto_debate WHERE voto = 'EN_CONTRA'")).isEqualTo(1);
            assertThat(contar(conexion, "SELECT count(*) FROM tbl_voto"))
                    .as("tbl_voto no se elimina durante la migración")
                    .isEqualTo(3);
            assertThat(contar(conexion,
                    "SELECT count(*) FROM participacion_debate WHERE id_ciudadano = 1003"))
                    .as("el voto de una cuenta que no es ciudadana no se copia")
                    .isZero();
            assertThat(columnas(conexion, "voto_debate"))
                    .as("voto_debate no guarda identidad del ciudadano")
                    .doesNotContain("id_ciudadano", "id_usuario");
            assertThat(comentarioTablaLegada(conexion)).contains("LEGADO");
        }

        assertThat(flyway(base, null).migrate().migrationsExecuted).isZero();
        assertThat(versionesAplicadas(base)).containsExactly("1", "2");
    }

    @Test
    void migracionCompletaDesdeCeroAplicaV1YV2SinDatosPrevios() throws SQLException {
        String base = crearBaseAislada();
        flyway(base, null).migrate();

        assertThat(versionesAplicadas(base)).containsExactly("1", "2");
        try (Connection conexion = conexion(base)) {
            assertThat(contar(conexion, "SELECT count(*) FROM participacion_debate")).isZero();
            assertThat(contar(conexion, "SELECT count(*) FROM voto_debate")).isZero();
        }
    }

    @Test
    void borradorV3RetiraElVinculoCiudadanoOpcionSinAlterarLosRecuentos() throws Exception {
        String base = crearBaseAislada();
        flyway(base, MigrationVersion.fromVersion("1")).migrate();
        try (Connection conexion = conexion(base)) {
            insertarDatosSinteticosV1(conexion);
        }
        flyway(base, null).migrate();

        String borrador = Files.readString(
                Path.of("db", "borradores", "V3__retirar_vinculo_legado_tbl_voto.BORRADOR.sql"), StandardCharsets.UTF_8);
        try (Connection conexion = conexion(base); Statement sentencia = conexion.createStatement()) {
            sentencia.execute(borrador);
        }

        try (Connection conexion = conexion(base)) {
            assertThat(contar(conexion, "SELECT count(*) FROM tbl_voto WHERE id_usuario IS NOT NULL")).isZero();
            assertThat(contar(conexion, "SELECT count(*) FROM tbl_voto WHERE id_debate = 2001")).isEqualTo(3);
            assertThat(contar(conexion, "SELECT count(*) FROM tbl_voto WHERE id_debate = 2001 AND voto = 'A_FAVOR'"))
                    .isEqualTo(2);
            assertThat(contar(conexion, "SELECT count(*) FROM voto_debate")).isEqualTo(2);
            assertThat(contar(conexion, "SELECT count(*) FROM participacion_debate")).isEqualTo(2);
        }
        assertThat(versionesAplicadas(base)).containsExactly("1", "2");
    }

    private String crearBaseAislada() throws SQLException {
        String base = "migracion_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        try (Connection admin = conexion(BASE_INICIAL);
             Statement sentencia = admin.createStatement()) {
            sentencia.execute("CREATE DATABASE \"" + base + "\"");
        }
        return base;
    }

    private static Flyway flyway(String base, MigrationVersion destino) {
        FluentConfiguration configuracion = Flyway.configure()
                .dataSource(urlJdbc(base), USUARIO_PRUEBA, PASSWORD_PRUEBA)
                .locations("classpath:db/migration")
                .cleanDisabled(true);
        if (destino != null) {
            configuracion.target(destino);
        }
        return configuracion.load();
    }

    private static void insertarDatosSinteticosV1(Connection conexion) throws SQLException {
        try (Statement sentencia = conexion.createStatement()) {
            sentencia.execute("""
                    INSERT INTO usuario (id_usuario, nombre, email, password, rol) VALUES
                      (1001, 'Sintetico A', 'sintetico-a@example.test', 'no-usado', 'CIUDADANO'),
                      (1002, 'Sintetico B', 'sintetico-b@example.test', 'no-usado', 'CIUDADANO'),
                      (1003, 'Sintetico Admin', 'sintetico-admin@example.test', 'no-usado', 'ADMINISTRADOR')
                    """);
            sentencia.execute("""
                    INSERT INTO ciudadano (id_usuario, dni, estado_verificacion, fecha_registro, fecha_resolucion) VALUES
                      (1001, 'SINT-A', 'VERIFICADO', now(), now()),
                      (1002, 'SINT-B', 'VERIFICADO', now(), now())
                    """);
            sentencia.execute("""
                    INSERT INTO tbl_debate (id_debate, titulo, descripcion, fecha_creacion, estado)
                    VALUES (2001, 'Debate sintetico', 'Descripcion sintetica', now(), 'EN_PROGRESO')
                    """);
            sentencia.execute("""
                    INSERT INTO tbl_voto (id_voto, voto, fecha_hora_voto, id_usuario, id_debate) VALUES
                      (3001, 'A_FAVOR', now(), 1001, 2001),
                      (3002, 'EN_CONTRA', now(), 1002, 2001),
                      (3003, 'A_FAVOR', now(), 1003, 2001)
                    """);
        }
    }

    private static boolean existeTabla(Connection conexion, String tabla) throws SQLException {
        return contar(conexion,
                "SELECT count(*) FROM information_schema.tables WHERE table_name = '" + tabla + "'") > 0;
    }

    private static List<String> columnas(Connection conexion, String tabla) throws SQLException {
        try (Statement sentencia = conexion.createStatement();
             var resultado = sentencia.executeQuery(
                     "SELECT column_name FROM information_schema.columns WHERE table_name = '" + tabla + "'")) {
            ArrayList<String> nombres = new ArrayList<>();
            while (resultado.next()) {
                nombres.add(resultado.getString(1));
            }
            return nombres;
        }
    }

    private static String comentarioTablaLegada(Connection conexion) throws SQLException {
        try (Statement sentencia = conexion.createStatement();
             var resultado = sentencia.executeQuery("SELECT obj_description('tbl_voto'::regclass, 'pg_class')")) {
            resultado.next();
            return resultado.getString(1);
        }
    }

    private static long contar(Connection conexion, String sql) throws SQLException {
        try (Statement sentencia = conexion.createStatement();
             var resultado = sentencia.executeQuery(sql)) {
            resultado.next();
            return resultado.getLong(1);
        }
    }

    private List<String> versionesAplicadas(String base) throws SQLException {
        try (Connection conexion = conexion(base);
             Statement sentencia = conexion.createStatement();
             var resultado = sentencia.executeQuery(
                     "SELECT version FROM flyway_schema_history WHERE version IS NOT NULL AND success ORDER BY installed_rank")) {
            ArrayList<String> versiones = new ArrayList<>();
            while (resultado.next()) {
                versiones.add(resultado.getString(1));
            }
            return versiones;
        }
    }
}
