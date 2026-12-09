package com.almavota.postgres;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.almavota.entity.Ciudadano;
import com.almavota.enums.EstadoVerificacion;
import com.almavota.enums.TipoRol;
import com.almavota.repository.CiudadanoRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Import(AislamientoPostgres.Configuracion.class)
class EsquemaYPersistenciaPostgresIT extends PostgresIntegrationTestSupport {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private CiudadanoRepository ciudadanoRepository;

    @Test
    void flywayAplicaV1YV2DesdeUnaBaseVacia() {
        List<Map<String, Object>> historial = jdbc.queryForList(
                "SELECT version, success FROM flyway_schema_history WHERE version IS NOT NULL ORDER BY installed_rank");

        assertThat(historial).extracting(fila -> fila.get("version")).containsExactly("1", "2");
        assertThat(historial).extracting(fila -> fila.get("success")).containsOnly(true);
    }

    @Test
    void tiposYNotNullDeLasColumnasCoincidenConLasMigraciones() {
        assertColumna("ciudadano", "dni", "character varying", 20, "YES");
        assertColumna("participacion", "id_ciudadano", "bigint", null, "NO");
        assertColumna("participacion", "id_propuesta", "bigint", null, "NO");
        assertColumna("participacion_debate", "id_debate", "bigint", null, "NO");
        assertColumna("voto_debate", "voto", "character varying", 20, "NO");
        assertColumna("voto_propuesta", "voto", "character varying", 20, "NO");
        assertColumna("tbl_debate", "creado_en", "timestamp with time zone", null, "NO");
    }

    @Test
    void clavesPrimariasForaneasYChecksExistenEnPostgres() {
        assertThat(restricciones("participacion_debate", "PRIMARY KEY")).isNotEmpty();
        assertThat(restricciones("voto_debate", "PRIMARY KEY")).isNotEmpty();
        assertThat(restricciones("participacion", "FOREIGN KEY")).hasSize(2);
        assertThat(restricciones("participacion_debate", "FOREIGN KEY")).hasSize(2);
        assertThat(restricciones("voto_debate", "CHECK")).contains("ck_voto_debate_opcion");
        assertThat(restricciones("voto_propuesta", "CHECK")).contains("ck_voto_propuesta_opcion");
        assertThat(restricciones("ciudadano", "CHECK")).contains("ck_ciudadano_resolucion");
    }

    @Test
    void indicesUnicosDeParticipacionExistenEnLaBase() {
        List<String> definiciones = jdbc.queryForList(
                "SELECT indexdef FROM pg_indexes WHERE indexname IN "
                        + "('uq_participacion_ciudadano_propuesta', 'uq_participacion_ciudadano_debate')",
                String.class);

        assertThat(definiciones).hasSize(2).allMatch(definicion -> definicion.startsWith("CREATE UNIQUE INDEX"));
    }

    @Test
    void laBaseRechazaOpcionesDeVotoFueraDeDominio() {
        long debate = insertarDebate();

        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO voto_debate (id_debate, voto) VALUES (?, 'NEUTRAL')", debate))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_voto_debate_opcion");
    }

    @Test
    void laBaseRechazaParticipacionDuplicadaSinDependerDeJava() {
        long ciudadano = insertarCiudadanoVerificado("DNI-DUP-1");
        long propuesta = insertarPropuesta();
        jdbc.update("INSERT INTO participacion (id_ciudadano, id_propuesta) VALUES (?, ?)", ciudadano, propuesta);

        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO participacion (id_ciudadano, id_propuesta) VALUES (?, ?)", ciudadano, propuesta))
                .isInstanceOf(DuplicateKeyException.class)
                .hasMessageContaining("uq_participacion_ciudadano_propuesta");
    }

    @Test
    void laBaseRechazaParticipacionDebateDuplicadaSinDependerDeJava() {
        long ciudadano = insertarCiudadanoVerificado("DNI-DUP-2");
        long debate = insertarDebate();
        jdbc.update("INSERT INTO participacion_debate (id_ciudadano, id_debate) VALUES (?, ?)", ciudadano, debate);

        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO participacion_debate (id_ciudadano, id_debate) VALUES (?, ?)", ciudadano, debate))
                .isInstanceOf(DuplicateKeyException.class)
                .hasMessageContaining("uq_participacion_ciudadano_debate");
    }

    @Test
    void laBaseRechazaParticipacionConCiudadanoInexistente() {
        long propuesta = insertarPropuesta();

        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO participacion (id_ciudadano, id_propuesta) VALUES (?, ?)", 999_999L, propuesta))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("participacion_id_ciudadano_fkey");
    }

    @Test
    void dniDeVeinteCaracteresSePersisteYVeintiunoSeRechaza() {
        Ciudadano limite = ciudadano("DNI-LIMITE", "a".repeat(20));
        ciudadanoRepository.saveAndFlush(limite);
        assertThat(ciudadanoRepository.findById(limite.getIdUsuario()))
                .get()
                .extracting(Ciudadano::getDni)
                .isEqualTo("a".repeat(20));

        Ciudadano excedido = ciudadano("DNI-EXCEDIDO", "b".repeat(21));
        assertThatThrownBy(() -> ciudadanoRepository.saveAndFlush(excedido))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void longitudDelDniEnInformationSchemaCoincideConElLimiteDeVeinte() {
        Integer longitud = jdbc.queryForObject(
                "SELECT character_maximum_length FROM information_schema.columns "
                        + "WHERE table_name = 'ciudadano' AND column_name = 'dni'",
                Integer.class);

        assertThat(longitud).isEqualTo(20);
    }

    private void assertColumna(String tabla, String columna, String tipo, Integer longitud, String nulable) {
        Map<String, Object> fila = jdbc.queryForMap(
                "SELECT data_type, character_maximum_length, is_nullable FROM information_schema.columns "
                        + "WHERE table_name = ? AND column_name = ?", tabla, columna);

        assertThat(fila.get("data_type")).isEqualTo(tipo);
        assertThat(fila.get("is_nullable")).isEqualTo(nulable);
        if (longitud != null) {
            assertThat(((Number) fila.get("character_maximum_length")).intValue()).isEqualTo(longitud);
        }
    }

    private List<String> restricciones(String tabla, String tipo) {
        return jdbc.queryForList(
                "SELECT constraint_name FROM information_schema.table_constraints "
                        + "WHERE table_name = ? AND constraint_type = ?",
                String.class, tabla, tipo);
    }

    private long insertarCiudadanoVerificado(String dni) {
        return jdbc.queryForObject(
                "WITH u AS (INSERT INTO usuario (nombre, email, password, rol) "
                        + "VALUES ('Ciudadano', ?, 'no-usado', 'CIUDADANO') RETURNING id_usuario) "
                        + "INSERT INTO ciudadano (id_usuario, dni, estado_verificacion, fecha_registro, fecha_resolucion) "
                        + "SELECT id_usuario, ?, 'VERIFICADO', now(), now() FROM u RETURNING id_usuario",
                Long.class, dni.toLowerCase() + "@example.test", dni);
    }

    private long insertarPropuesta() {
        return jdbc.queryForObject(
                "INSERT INTO tbl_propuesta (titulo, estado, categoria) VALUES ('Propuesta', 'EN_PROGRESO', 'GENERAL') "
                        + "RETURNING id_propuesta",
                Long.class);
    }

    private long insertarDebate() {
        return jdbc.queryForObject(
                "INSERT INTO tbl_debate (titulo, estado, creado_en, actualizado_en) "
                        + "VALUES ('Debate', 'EN_PROGRESO', now(), now()) RETURNING id_debate",
                Long.class);
    }

    private Ciudadano ciudadano(String prefijo, String dni) {
        Ciudadano ciudadano = new Ciudadano();
        ciudadano.setNombre("Ciudadano de prueba");
        ciudadano.setEmail(prefijo.toLowerCase() + "@example.test");
        ciudadano.setPassword("no-usado");
        ciudadano.setRol(TipoRol.CIUDADANO);
        ciudadano.setDni(dni);
        ciudadano.setEstadoVerificacion(EstadoVerificacion.PENDIENTE);
        ciudadano.setFechaRegistro(Instant.now());
        return ciudadano;
    }
}
