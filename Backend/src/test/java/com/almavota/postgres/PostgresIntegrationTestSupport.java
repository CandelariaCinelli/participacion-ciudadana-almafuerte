package com.almavota.postgres;

import com.almavota.AlmaVotaApplication;
import org.junit.jupiter.api.BeforeAll;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Base de la suite PostgreSQL real (Testcontainers).
 *
 * <ul>
 *   <li>Un único contenedor efímero por ejecución de JVM, con imagen oficial fijada y sin volúmenes:
 *       los datos viven en tmpfs y desaparecen con el contenedor.</li>
 *   <li>Puerto asignado dinámicamente por Testcontainers.</li>
 *   <li>Una base de datos nueva y vacía por clase de prueba, verificada antes de que Spring arranque.</li>
 *   <li>Credenciales ficticias exclusivas de pruebas, generadas en cada ejecución.</li>
 *   <li>Flyway con clean deshabilitado y uploads/adjuntos en directorios temporales.</li>
 * </ul>
 */
@SpringBootTest(classes = AlmaVotaApplication.class)
public abstract class PostgresIntegrationTestSupport {

    protected static final String IMAGEN_POSTGRES = "postgres:17.6-alpine";
    protected static final String USUARIO_PRUEBA = "prueba_almavota";
    protected static final String PASSWORD_PRUEBA = "prueba-" + UUID.randomUUID();
    protected static final String BASE_INICIAL = "almavota_prueba_base";
    private static final String CLAVE_JWT_PRUEBA = "clave-ficticia-solo-pruebas-postgres-0123456789";
    private static final String URL_PUSH_DESCARTADA = "http://127.0.0.1:9";

    protected static final PostgreSQLContainer POSTGRES;
    protected static final Path DIRECTORIO_TEMPORAL;

    private static String baseDeClase;

    static {
        if (!DockerClientFactory.instance().isDockerAvailable()) {
            throw new IllegalStateException(
                    "Docker no está disponible: la suite PostgreSQL no puede ejecutarse. "
                            + "Las pruebas no se omiten; inicie Docker Desktop y vuelva a ejecutar.");
        }
        POSTGRES = new PostgreSQLContainer(DockerImageName.parse(IMAGEN_POSTGRES))
                .withDatabaseName(BASE_INICIAL)
                .withUsername(USUARIO_PRUEBA)
                .withPassword(PASSWORD_PRUEBA)
                .withTmpFs(Map.of("/var/lib/postgresql/data", "rw"));
        POSTGRES.start();
        Runtime.getRuntime().addShutdownHook(new Thread(POSTGRES::stop));
        try {
            DIRECTORIO_TEMPORAL = Files.createTempDirectory("almavota-pg-");
        } catch (java.io.IOException error) {
            throw new IllegalStateException("No se pudo crear el directorio temporal de pruebas.", error);
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> borrarRecursivo(DIRECTORIO_TEMPORAL)));
    }

    private static void borrarRecursivo(Path directorio) {
        try (Stream<Path> rutas = Files.walk(directorio)) {
            rutas.sorted(Comparator.reverseOrder()).forEach(ruta -> ruta.toFile().delete());
        } catch (IOException ignorado) {
            // La limpieza es best effort: el directorio está fuera del repositorio.
        }
    }

    @BeforeAll
    static void crearBaseVaciaParaLaClase() throws SQLException {
        baseDeClase = "prueba_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        try (Connection admin = conexion(BASE_INICIAL);
             Statement sentencia = admin.createStatement()) {
            sentencia.execute("CREATE DATABASE \"" + baseDeClase + "\"");
        }
        try (Connection nueva = conexion(baseDeClase);
             Statement sentencia = nueva.createStatement();
             ResultSet resultado = sentencia.executeQuery(
                     "SELECT count(*) FROM information_schema.tables "
                             + "WHERE table_schema NOT IN ('pg_catalog', 'information_schema')")) {
            resultado.next();
            if (resultado.getLong(1) != 0) {
                throw new IllegalStateException("La base de datos de prueba no está vacía al iniciar.");
            }
        }
    }

    @DynamicPropertySource
    static void configurarPostgresDeClase(DynamicPropertyRegistry registro) {
        String url = urlJdbc(baseDeClase);
        AislamientoPostgres.activar(new AislamientoPostgres.Esperado(
                url,
                USUARIO_PRUEBA,
                PASSWORD_PRUEBA,
                DIRECTORIO_TEMPORAL,
                URL_PUSH_DESCARTADA
        ));
        registro.add("spring.datasource.url", () -> url);
        registro.add("spring.datasource.username", () -> USUARIO_PRUEBA);
        registro.add("spring.datasource.password", () -> PASSWORD_PRUEBA);
        registro.add("spring.flyway.enabled", () -> "true");
        registro.add("spring.flyway.clean-disabled", () -> "true");
        registro.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registro.add("almavota.jwt.secret", () -> CLAVE_JWT_PRUEBA);
        registro.add("almavota.uploads.directorio", () -> DIRECTORIO_TEMPORAL.resolve("uploads").toString());
        registro.add("almavota.adjuntos.directorio", () -> DIRECTORIO_TEMPORAL.resolve("adjuntos").toString());
        registro.add("almavota.push.expo.url", () -> URL_PUSH_DESCARTADA);
    }

    protected static String baseDeClase() {
        return baseDeClase;
    }

    protected static String urlJdbc(String base) {
        return "jdbc:postgresql://" + POSTGRES.getHost() + ":" + POSTGRES.getMappedPort(5432) + "/" + base;
    }

    protected static Connection conexion(String base) throws SQLException {
        return DriverManager.getConnection(urlJdbc(base), USUARIO_PRUEBA, PASSWORD_PRUEBA);
    }
}
