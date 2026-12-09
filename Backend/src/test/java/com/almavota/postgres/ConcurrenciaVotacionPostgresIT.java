package com.almavota.postgres;

import com.almavota.dto.ResultadoDTO;
import com.almavota.dto.VotoResponseDTO;
import com.almavota.entity.Ciudadano;
import com.almavota.entity.Debate;
import com.almavota.entity.Propuesta;
import com.almavota.enums.EstadoVerificacion;
import com.almavota.enums.TipoCategoria;
import com.almavota.enums.TipoEstado;
import com.almavota.enums.TipoRol;
import com.almavota.enums.TipoVoto;
import com.almavota.repository.CiudadanoRepository;
import com.almavota.repository.DebateRepository;
import com.almavota.repository.PropuestaRepository;
import com.almavota.service.ResultadoService;
import com.almavota.service.VotoService;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Method;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Concurrencia real de votación contra PostgreSQL.
 *
 * <p>Cada hilo ejecuta su propia transacción (la del servicio). Los datos de partida se confirman con
 * repositorios fuera de cualquier transacción de prueba, de modo que los trabajadores los ven. Los hilos
 * arrancan a la vez mediante CyclicBarrier con tiempo máximo de espera, y el ejecutor se libera siempre.
 */
@Import(AislamientoPostgres.Configuracion.class)
class ConcurrenciaVotacionPostgresIT extends PostgresIntegrationTestSupport {

    private static final long TIMEOUT_SEGUNDOS = 30;
    private static final int CIUDADANOS_SIMULTANEOS = 25;
    private static final String TRIGGER_FALLO = "prueba_fallo_registro_voto";

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private VotoService votoService;

    @Autowired
    private ResultadoService resultadoService;

    @Autowired
    private CiudadanoRepository ciudadanoRepository;

    @Autowired
    private PropuestaRepository propuestaRepository;

    @Autowired
    private DebateRepository debateRepository;

    private ExecutorService ejecutor;

    @BeforeEach
    void limpiarYPrepararEjecutor() {
        jdbc.execute("TRUNCATE TABLE voto_propuesta, voto_debate, participacion, participacion_debate, "
                + "tbl_voto, propuesta_imagenes, debate_imagenes, propuesta_adjuntos, historial_propuesta, "
                + "historial_debate, historial_verificacion, tbl_comentario, tbl_propuesta, tbl_debate, "
                + "tbl_dispositivo_push, ciudadano, administrador, auditor, usuario RESTART IDENTITY CASCADE");
        ejecutor = Executors.newFixedThreadPool(CIUDADANOS_SIMULTANEOS + 2);
    }

    @AfterEach
    void liberarEjecutorYRetirarFallos() throws InterruptedException {
        ejecutor.shutdownNow();
        assertThat(ejecutor.awaitTermination(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS))
                .as("el ejecutor debe liberarse")
                .isTrue();
        jdbc.execute("DROP TRIGGER IF EXISTS " + TRIGGER_FALLO + " ON voto_propuesta");
        jdbc.execute("DROP FUNCTION IF EXISTS " + TRIGGER_FALLO + "()");
    }

    @Test
    void mismoCiudadanoEnviaDosSolicitudesSimultaneasSobreUnaPropuesta() throws Exception {
        Ciudadano ciudadano = crearCiudadano("dup-prop", EstadoVerificacion.VERIFICADO);
        Propuesta propuesta = crearPropuesta(TipoEstado.EN_PROGRESO);

        List<Desenlace> desenlaces = ejecutarSimultaneamente(List.of(
                () -> votoService.votarPropuesta(ciudadano.getIdUsuario(), propuesta.getIdPropuesta(), TipoVoto.A_FAVOR),
                () -> votoService.votarPropuesta(ciudadano.getIdUsuario(), propuesta.getIdPropuesta(), TipoVoto.A_FAVOR)
        ));

        assertExactamenteUnoAceptadoYRechazoControlado(desenlaces, 409, "VOTO_DUPLICADO");
        assertThat(participaciones("participacion", "id_propuesta", propuesta.getIdPropuesta())).isEqualTo(1);
        assertThat(votos("voto_propuesta", propuesta.getIdPropuesta())).isEqualTo(1);
        assertSinInconsistencias(propuesta.getIdPropuesta());
    }

    @Test
    void mismoCiudadanoEnviaDosSolicitudesSimultaneasSobreUnDebate() throws Exception {
        Ciudadano ciudadano = crearCiudadano("dup-deb", EstadoVerificacion.VERIFICADO);
        Debate debate = crearDebate();

        List<Desenlace> desenlaces = ejecutarSimultaneamente(List.of(
                () -> votoService.votarDebate(ciudadano.getIdUsuario(), debate.getIdDebate(), TipoVoto.EN_CONTRA),
                () -> votoService.votarDebate(ciudadano.getIdUsuario(), debate.getIdDebate(), TipoVoto.EN_CONTRA)
        ));

        assertExactamenteUnoAceptadoYRechazoControlado(desenlaces, 409, "VOTO_DUPLICADO");
        assertThat(participacionesDebate(debate.getIdDebate())).isEqualTo(1);
        assertThat(votosDebate(debate.getIdDebate())).isEqualTo(1);
    }

    @Test
    void muchosCiudadanosVotanSimultaneamenteSobreLaMismaPropuesta() throws Exception {
        Propuesta propuesta = crearPropuesta(TipoEstado.EN_PROGRESO);
        List<Ciudadano> ciudadanos = new ArrayList<>();
        List<Callable<VotoResponseDTO>> operaciones = new ArrayList<>();
        for (int i = 0; i < CIUDADANOS_SIMULTANEOS; i++) {
            Ciudadano ciudadano = crearCiudadano("masa-" + i, EstadoVerificacion.VERIFICADO);
            ciudadanos.add(ciudadano);
            TipoVoto opcion = i % 2 == 0 ? TipoVoto.A_FAVOR : TipoVoto.EN_CONTRA;
            operaciones.add(() -> votoService.votarPropuesta(ciudadano.getIdUsuario(), propuesta.getIdPropuesta(), opcion));
        }

        List<Desenlace> desenlaces = ejecutarSimultaneamente(operaciones);

        assertThat(desenlaces).filteredOn(Desenlace::aceptado).hasSize(CIUDADANOS_SIMULTANEOS);
        assertThat(desenlaces).allSatisfy(desenlace -> assertThat(desenlace.inesperado()).isNull());
        assertThat(participaciones("participacion", "id_propuesta", propuesta.getIdPropuesta()))
                .isEqualTo(CIUDADANOS_SIMULTANEOS);
        assertThat(votos("voto_propuesta", propuesta.getIdPropuesta())).isEqualTo(CIUDADANOS_SIMULTANEOS);
        assertSinInconsistencias(propuesta.getIdPropuesta());
        assertThat(duplicadosDeParticipacion(propuesta.getIdPropuesta())).isZero();

        ResultadoDTO resultado = resultadoService.obtenerResultadosPropuesta(propuesta.getIdPropuesta());
        long aFavor = votosPorOpcion(propuesta.getIdPropuesta(), "A_FAVOR");
        long enContra = votosPorOpcion(propuesta.getIdPropuesta(), "EN_CONTRA");
        assertThat(resultado.getTotalVotos()).isEqualTo(CIUDADANOS_SIMULTANEOS);
        assertThat(aFavor + enContra).isEqualTo(CIUDADANOS_SIMULTANEOS);
        assertThat(aFavor).isEqualTo(13);
        assertThat(enContra).isEqualTo(12);
    }

    @Test
    void votoDuplicadoPosteriorAUnaParticipacionExistenteEsRechazado() {
        Ciudadano ciudadano = crearCiudadano("posterior", EstadoVerificacion.VERIFICADO);
        Propuesta propuesta = crearPropuesta(TipoEstado.EN_PROGRESO);
        votoService.votarPropuesta(ciudadano.getIdUsuario(), propuesta.getIdPropuesta(), TipoVoto.A_FAVOR);

        assertThatThrownBy(() -> votoService.votarPropuesta(
                ciudadano.getIdUsuario(), propuesta.getIdPropuesta(), TipoVoto.EN_CONTRA))
                .isInstanceOfSatisfying(ResponseStatusException.class, error -> {
                    assertThat(error.getStatusCode().value()).isEqualTo(409);
                    assertThat(error.getReason()).isEqualTo("VOTO_DUPLICADO");
                });

        assertThat(participaciones("participacion", "id_propuesta", propuesta.getIdPropuesta())).isEqualTo(1);
        assertThat(votos("voto_propuesta", propuesta.getIdPropuesta())).isEqualTo(1);
    }

    @Test
    void ciudadanoNoVerificadoNoPuedeVotar() {
        Ciudadano pendiente = crearCiudadano("pendiente", EstadoVerificacion.PENDIENTE);
        Propuesta propuesta = crearPropuesta(TipoEstado.EN_PROGRESO);

        assertThatThrownBy(() -> votoService.votarPropuesta(
                pendiente.getIdUsuario(), propuesta.getIdPropuesta(), TipoVoto.A_FAVOR))
                .isInstanceOfSatisfying(ResponseStatusException.class, error -> {
                    assertThat(error.getStatusCode().value()).isEqualTo(403);
                    assertThat(error.getReason()).isEqualTo("CIUDADANO_NO_VERIFICADO");
                });

        assertThat(participaciones("participacion", "id_propuesta", propuesta.getIdPropuesta())).isZero();
        assertThat(votos("voto_propuesta", propuesta.getIdPropuesta())).isZero();
    }

    @Test
    void votacionCerradaRechazaElVotoSinRegistrarNada() {
        Ciudadano ciudadano = crearCiudadano("cerrada", EstadoVerificacion.VERIFICADO);
        Propuesta cerrada = crearPropuesta(TipoEstado.TERMINADO);

        assertThatThrownBy(() -> votoService.votarPropuesta(
                ciudadano.getIdUsuario(), cerrada.getIdPropuesta(), TipoVoto.A_FAVOR))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode().value()).isEqualTo(423));

        assertThat(participaciones("participacion", "id_propuesta", cerrada.getIdPropuesta())).isZero();
        assertThat(votos("voto_propuesta", cerrada.getIdPropuesta())).isZero();
    }

    @Test
    void opcionInvalidaRechazaElVotoSinRegistrarNada() {
        Ciudadano ciudadano = crearCiudadano("opcion", EstadoVerificacion.VERIFICADO);
        Propuesta propuesta = crearPropuesta(TipoEstado.EN_PROGRESO);

        assertThatThrownBy(() -> votoService.votarPropuesta(ciudadano.getIdUsuario(), propuesta.getIdPropuesta(), null))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode().value()).isEqualTo(400));

        assertThat(participaciones("participacion", "id_propuesta", propuesta.getIdPropuesta())).isZero();
        assertThat(votos("voto_propuesta", propuesta.getIdPropuesta())).isZero();
    }

    @Test
    void fallaDuranteElRegistroDeVotoRevierteLaParticipacion() {
        Ciudadano ciudadano = crearCiudadano("rollback", EstadoVerificacion.VERIFICADO);
        Propuesta propuesta = crearPropuesta(TipoEstado.EN_PROGRESO);
        jdbc.execute("CREATE OR REPLACE FUNCTION " + TRIGGER_FALLO + "() RETURNS trigger LANGUAGE plpgsql AS $$ "
                + "BEGIN RAISE EXCEPTION 'fallo simulado durante el registro del voto'; END; $$");
        jdbc.execute("CREATE TRIGGER " + TRIGGER_FALLO + " BEFORE INSERT ON voto_propuesta "
                + "FOR EACH ROW EXECUTE FUNCTION " + TRIGGER_FALLO + "()");

        assertThatThrownBy(() -> votoService.votarPropuesta(
                ciudadano.getIdUsuario(), propuesta.getIdPropuesta(), TipoVoto.A_FAVOR))
                .isInstanceOf(DataAccessException.class);

        assertThat(participaciones("participacion", "id_propuesta", propuesta.getIdPropuesta()))
                .as("la participación debe revertirse junto con el voto fallido")
                .isZero();
        assertThat(votos("voto_propuesta", propuesta.getIdPropuesta())).isZero();

        jdbc.execute("DROP TRIGGER " + TRIGGER_FALLO + " ON voto_propuesta");
        votoService.votarPropuesta(ciudadano.getIdUsuario(), propuesta.getIdPropuesta(), TipoVoto.A_FAVOR);

        assertThat(participaciones("participacion", "id_propuesta", propuesta.getIdPropuesta())).isEqualTo(1);
        assertThat(votos("voto_propuesta", propuesta.getIdPropuesta())).isEqualTo(1);
    }

    @Test
    void documentaLaCorrelacionPorOrdenDeInsercionEnVotosDeDebate() {
        Debate debate = crearDebate();
        List<Long> ciudadanos = List.of(
                crearCiudadano("orden-1", EstadoVerificacion.VERIFICADO).getIdUsuario(),
                crearCiudadano("orden-2", EstadoVerificacion.VERIFICADO).getIdUsuario(),
                crearCiudadano("orden-3", EstadoVerificacion.VERIFICADO).getIdUsuario());
        List<TipoVoto> opciones = List.of(TipoVoto.A_FAVOR, TipoVoto.EN_CONTRA, TipoVoto.EN_CONTRA);
        for (int i = 0; i < ciudadanos.size(); i++) {
            votoService.votarDebate(ciudadanos.get(i), debate.getIdDebate(), opciones.get(i));
        }

        List<Long> participantesPorOrden = jdbc.queryForList(
                "SELECT id_ciudadano FROM participacion_debate WHERE id_debate = ? ORDER BY id",
                Long.class, debate.getIdDebate());
        List<String> votosPorOrden = jdbc.queryForList(
                "SELECT voto FROM voto_debate WHERE id_debate = ? ORDER BY id",
                String.class, debate.getIdDebate());

        assertThat(participantesPorOrden).containsExactlyElementsOf(ciudadanos);
        assertThat(votosPorOrden).containsExactly("A_FAVOR", "EN_CONTRA", "EN_CONTRA");
    }

    @Test
    void elBloqueoPesimistaDeLaPropuestaSigueVigente() throws NoSuchMethodException {
        Method metodo = PropuestaRepository.class.getMethod("findByIdForUpdate", Long.class);
        assertThat(metodo.getAnnotation(org.springframework.data.jpa.repository.Lock.class)).isNotNull();
        assertThat(metodo.getAnnotation(org.springframework.data.jpa.repository.Lock.class).value())
                .isEqualTo(LockModeType.PESSIMISTIC_WRITE);
    }

    private void assertExactamenteUnoAceptadoYRechazoControlado(List<Desenlace> desenlaces,
                                                                int estadoEsperado, String motivoEsperado) {
        assertThat(desenlaces).filteredOn(Desenlace::aceptado).hasSize(1);
        assertThat(desenlaces).filteredOn(desenlace -> !desenlace.aceptado())
                .allSatisfy(desenlace -> {
                    assertThat(desenlace.estadoHttp()).isEqualTo(estadoEsperado);
                    assertThat(desenlace.motivo()).isEqualTo(motivoEsperado);
                });
        assertThat(desenlaces).allSatisfy(desenlace -> assertThat(desenlace.inesperado()).isNull());
    }

    private void assertSinInconsistencias(Long idPropuesta) {
        assertThat(participaciones("participacion", "id_propuesta", idPropuesta))
                .isEqualTo(votos("voto_propuesta", idPropuesta));
    }

    private List<Desenlace> ejecutarSimultaneamente(List<Callable<VotoResponseDTO>> operaciones) throws Exception {
        CyclicBarrier barrera = new CyclicBarrier(operaciones.size());
        List<Future<Desenlace>> futuros = new ArrayList<>();
        for (Callable<VotoResponseDTO> operacion : operaciones) {
            futuros.add(ejecutor.submit(() -> {
                barrera.await(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
                try {
                    operacion.call();
                    return new Desenlace(true, 200, null, null);
                } catch (ResponseStatusException error) {
                    return new Desenlace(false, error.getStatusCode().value(), error.getReason(), null);
                } catch (RuntimeException error) {
                    return new Desenlace(false, 500, null, error.getClass().getName());
                }
            }));
        }
        List<Desenlace> desenlaces = new ArrayList<>();
        for (Future<Desenlace> futuro : futuros) {
            desenlaces.add(futuro.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS));
        }
        return desenlaces;
    }

    private record Desenlace(boolean aceptado, int estadoHttp, String motivo, String inesperado) {
    }

    private Ciudadano crearCiudadano(String etiqueta, EstadoVerificacion estado) {
        Ciudadano ciudadano = new Ciudadano();
        ciudadano.setNombre("Ciudadano " + etiqueta);
        ciudadano.setEmail(etiqueta + "-" + UUID.randomUUID().toString().substring(0, 8) + "@example.test");
        ciudadano.setPassword("no-usado");
        ciudadano.setRol(TipoRol.CIUDADANO);
        ciudadano.setDni("D" + UUID.randomUUID().toString().replace("-", "").substring(0, 19));
        ciudadano.setEstadoVerificacion(estado);
        ciudadano.setFechaRegistro(Instant.now());
        if (estado != EstadoVerificacion.PENDIENTE) {
            ciudadano.setFechaResolucion(Instant.now());
        }
        return ciudadanoRepository.saveAndFlush(ciudadano);
    }

    private Propuesta crearPropuesta(TipoEstado estado) {
        return propuestaRepository.saveAndFlush(Propuesta.builder()
                .titulo("Propuesta de prueba")
                .descripcion("Propuesta sintética para concurrencia")
                .fechaCreacion(LocalDate.now())
                .estado(estado)
                .categoria(TipoCategoria.GENERAL)
                .imagenes(new ArrayList<>())
                .build());
    }

    private Debate crearDebate() {
        return debateRepository.saveAndFlush(Debate.builder()
                .titulo("Debate de prueba")
                .descripcion("Debate sintético para concurrencia")
                .fechaCreacion(new Date())
                .estado(TipoEstado.EN_PROGRESO)
                .imagenes(new ArrayList<>())
                .build());
    }

    private long participaciones(String tabla, String columna, Long id) {
        return jdbc.queryForObject("SELECT count(*) FROM " + tabla + " WHERE " + columna + " = ?", Long.class, id);
    }

    private long participacionesDebate(Long idDebate) {
        return participaciones("participacion_debate", "id_debate", idDebate);
    }

    private long votos(String tabla, Long idPropuesta) {
        return jdbc.queryForObject("SELECT count(*) FROM " + tabla + " WHERE id_propuesta = ?", Long.class, idPropuesta);
    }

    private long votosDebate(Long idDebate) {
        return jdbc.queryForObject("SELECT count(*) FROM voto_debate WHERE id_debate = ?", Long.class, idDebate);
    }

    private long votosPorOpcion(Long idPropuesta, String opcion) {
        return jdbc.queryForObject(
                "SELECT count(*) FROM voto_propuesta WHERE id_propuesta = ? AND voto = ?",
                Long.class, idPropuesta, opcion);
    }

    private long duplicadosDeParticipacion(Long idPropuesta) {
        return jdbc.queryForObject(
                "SELECT count(*) FROM (SELECT id_ciudadano FROM participacion WHERE id_propuesta = ? "
                        + "GROUP BY id_ciudadano HAVING count(*) > 1) d",
                Long.class, idPropuesta);
    }
}
