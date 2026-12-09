package com.almavota.security;

import com.almavota.support.RelojManual;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LimitadorIntentosLoginTest {
    private static final String ORIGEN_A = "203.0.113.10";
    private static final String ORIGEN_B = "203.0.113.20";
    private static final Duration VENTANA = Duration.ofMinutes(15);
    private static final Duration BLOQUEO = Duration.ofMinutes(15);

    private RelojManual reloj;
    private LimitadorIntentosLogin limitador;

    @BeforeEach
    void prepararLimitador() {
        reloj = new RelojManual(Instant.parse("2026-01-01T10:00:00Z"));
        limitador = new LimitadorIntentosLogin(reloj, 5, 30, VENTANA, BLOQUEO, 10_000);
    }

    @Test
    void permiteIntentosMientrasNoSeAlcanceElLimiteDeLaCuenta() {
        fallar("ana@example.test", ORIGEN_A, 4);

        assertThatCode(() -> limitador.exigirPermitido("ana@example.test", ORIGEN_A)).doesNotThrowAnyException();
    }

    @Test
    void bloqueaLaCuentaAlQuintoFalloConRespuesta429() {
        fallar("ana@example.test", ORIGEN_A, 5);

        assertBloqueado("ana@example.test", ORIGEN_A);
    }

    @Test
    void tratasLaCuentaComoIgualSinImportarMayusculasNiEspaciosExternos() {
        fallar("  Ana@Example.test ", ORIGEN_A, 5);

        assertBloqueado("ana@example.test", ORIGEN_A);
    }

    @Test
    void desbloqueaTrasExpirarElBloqueoSinReiniciarElServidor() {
        fallar("ana@example.test", ORIGEN_A, 5);
        reloj.avanzar(BLOQUEO.minusSeconds(1));
        assertBloqueado("ana@example.test", ORIGEN_A);

        reloj.avanzar(Duration.ofSeconds(1));

        assertThatCode(() -> limitador.exigirPermitido("ana@example.test", ORIGEN_A)).doesNotThrowAnyException();
    }

    @Test
    void independizaLasCuentasEntreSi() {
        fallar("ana@example.test", ORIGEN_A, 5);

        assertThatCode(() -> limitador.exigirPermitido("beto@example.test", ORIGEN_B)).doesNotThrowAnyException();
    }

    @Test
    void bloqueaElOrigenQueSuperaSuLimiteSinAfectarOtroOrigen() {
        for (int i = 0; i < 30; i++) {
            limitador.registrarFallo("cuenta" + i + "@example.test", ORIGEN_A);
        }

        assertBloqueado("nueva@example.test", ORIGEN_A);
        assertThatCode(() -> limitador.exigirPermitido("nueva@example.test", ORIGEN_B)).doesNotThrowAnyException();
    }

    @Test
    void reiniciaElContadorDeLaCuentaTrasUnLoginCorrecto() {
        fallar("ana@example.test", ORIGEN_A, 4);
        limitador.registrarExito("ana@example.test");
        fallar("ana@example.test", ORIGEN_A, 4);

        assertThatCode(() -> limitador.exigirPermitido("ana@example.test", ORIGEN_A)).doesNotThrowAnyException();
    }

    @Test
    void reiniciaLosFallosCuandoVencelaVentanaSinBloqueo() {
        fallar("ana@example.test", ORIGEN_A, 4);
        reloj.avanzar(VENTANA);
        fallar("ana@example.test", ORIGEN_A, 4);

        assertThatCode(() -> limitador.exigirPermitido("ana@example.test", ORIGEN_A)).doesNotThrowAnyException();
    }

    @Test
    void contabilizaFallosConcurrentesSinPerderIncrementos() throws Exception {
        int hilos = 5;
        ExecutorService ejecutor = Executors.newFixedThreadPool(hilos);
        CountDownLatch arranque = new CountDownLatch(1);
        try {
            List<Future<?>> tareas = new java.util.ArrayList<>();
            for (int i = 0; i < hilos; i++) {
                tareas.add(ejecutor.submit(() -> {
                    arranque.await();
                    limitador.registrarFallo("concurrente@example.test", ORIGEN_A);
                    return null;
                }));
            }
            arranque.countDown();
            for (Future<?> tarea : tareas) {
                tarea.get();
            }
        } finally {
            ejecutor.shutdownNow();
        }

        assertBloqueado("concurrente@example.test", ORIGEN_A);
    }

    @Test
    void limitaElCrecimientoDeMemoriaExpulsandoRegistrosAntiguos() {
        LimitadorIntentosLogin acotado = new LimitadorIntentosLogin(reloj, 5, 30, VENTANA, BLOQUEO, 3);

        for (int i = 0; i < 10; i++) {
            acotado.registrarFallo("cuenta" + i + "@example.test", "origen-" + i);
        }

        assertThat(acotado.registrosActivos()).isLessThanOrEqualTo(3);
    }

    private void fallar(String cuenta, String origen, int veces) {
        for (int i = 0; i < veces; i++) {
            limitador.registrarFallo(cuenta, origen);
        }
    }

    private void assertBloqueado(String cuenta, String origen) {
        assertThatThrownBy(() -> limitador.exigirPermitido(cuenta, origen))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(fallo -> ((ResponseStatusException) fallo).getStatusCode())
                .isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }
}
