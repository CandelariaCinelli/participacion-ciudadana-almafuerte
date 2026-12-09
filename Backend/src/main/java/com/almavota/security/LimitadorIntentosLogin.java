package com.almavota.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limita los intentos fallidos de inicio de sesión por cuenta y por origen.
 *
 * <p>Estado en memoria: no se comparte entre instancias de la aplicación. Con varias réplicas,
 * cada una aplica su propio límite. El origen se toma solo de la conexión (sin cabeceras de proxy),
 * por lo que detrás de un proxy compartido todos los usuarios cuentan como un mismo origen.
 */
@Component
public class LimitadorIntentosLogin {
    private static final String ORIGEN_DESCONOCIDO = "desconocido";

    private final Clock reloj;
    private final int maximoIntentosCuenta;
    private final int maximoIntentosOrigen;
    private final Duration ventana;
    private final Duration bloqueo;
    private final int maximoRegistros;
    private final ConcurrentHashMap<String, Contador> contadores = new ConcurrentHashMap<>();

    public LimitadorIntentosLogin(
            Clock reloj,
            @Value("${almavota.login.max-intentos-cuenta:5}") int maximoIntentosCuenta,
            @Value("${almavota.login.max-intentos-origen:30}") int maximoIntentosOrigen,
            @Value("${almavota.login.ventana:PT15M}") Duration ventana,
            @Value("${almavota.login.bloqueo:PT15M}") Duration bloqueo,
            @Value("${almavota.login.max-registros:10000}") int maximoRegistros
    ) {
        this.reloj = reloj;
        this.maximoIntentosCuenta = maximoIntentosCuenta;
        this.maximoIntentosOrigen = maximoIntentosOrigen;
        this.ventana = ventana;
        this.bloqueo = bloqueo;
        this.maximoRegistros = maximoRegistros;
    }

    /** Responde 429 si la cuenta o el origen están bloqueados en este momento. */
    public void exigirPermitido(String cuenta, String origen) {
        Instant ahora = reloj.instant();
        if (bloqueado(claveCuenta(cuenta), ahora) || bloqueado(claveOrigen(origen), ahora)) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiados intentos fallidos. Esperá unos minutos antes de volver a intentarlo."
            );
        }
    }

    public void registrarFallo(String cuenta, String origen) {
        Instant ahora = reloj.instant();
        acumularFallo(claveCuenta(cuenta), maximoIntentosCuenta, ahora);
        acumularFallo(claveOrigen(origen), maximoIntentosOrigen, ahora);
        limitarTamano(ahora);
    }

    public void registrarExito(String cuenta) {
        contadores.remove(claveCuenta(cuenta));
    }

    int registrosActivos() {
        return contadores.size();
    }

    private void acumularFallo(String clave, int maximo, Instant ahora) {
        contadores.compute(clave, (llave, actual) -> {
            Contador base = actual == null || vencido(actual, ahora) ? Contador.nuevo(ahora) : actual;
            int intentos = base.intentos() + 1;
            Instant bloqueadoHasta = intentos >= maximo ? ahora.plus(bloqueo) : base.bloqueadoHasta();
            return new Contador(intentos, base.inicio(), bloqueadoHasta);
        });
    }

    private boolean bloqueado(String clave, Instant ahora) {
        Contador actual = contadores.get(clave);
        return actual != null
                && actual.bloqueadoHasta() != null
                && ahora.isBefore(actual.bloqueadoHasta());
    }

    private boolean vencido(Contador contador, Instant ahora) {
        Instant vencimiento = contador.bloqueadoHasta() != null
                ? contador.bloqueadoHasta()
                : contador.inicio().plus(ventana);
        return !ahora.isBefore(vencimiento);
    }

    /** Elimina registros vencidos y, si aún excede el tope, los más antiguos. */
    private void limitarTamano(Instant ahora) {
        if (contadores.size() <= maximoRegistros) {
            return;
        }
        contadores.entrySet().removeIf(entrada -> vencido(entrada.getValue(), ahora));
        int excedente = contadores.size() - maximoRegistros;
        if (excedente > 0) {
            contadores.entrySet().stream()
                    .sorted(Comparator.comparing(entrada -> entrada.getValue().inicio()))
                    .limit(excedente)
                    .map(Map.Entry::getKey)
                    .toList()
                    .forEach(contadores::remove);
        }
    }

    private static String claveCuenta(String cuenta) {
        String normalizada = cuenta == null ? "" : cuenta.trim().toLowerCase(Locale.ROOT);
        return "cuenta:" + normalizada;
    }

    private static String claveOrigen(String origen) {
        return "origen:" + (origen == null || origen.isBlank() ? ORIGEN_DESCONOCIDO : origen);
    }

    private record Contador(int intentos, Instant inicio, Instant bloqueadoHasta) {
        static Contador nuevo(Instant inicio) {
            return new Contador(0, inicio, null);
        }
    }
}
