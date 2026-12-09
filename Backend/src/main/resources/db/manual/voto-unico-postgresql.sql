-- AlmaVota: diagnóstico y propuesta para garantizar voto único.
-- Este archivo es deliberadamente de solo diagnóstico: el DDL está comentado.
-- No ejecutar sobre la base compartida sin autorización y ventana acordada.
-- Ejecutar las consultas en la base aprobada y con el schema correcto en search_path.
-- Los nombres físicos esperados derivan de Voto y del naming strategy de Hibernate:
-- tbl_voto(id_voto, id_usuario, id_propuesta, id_debate, voto),
-- usuario(id_usuario), ciudadano(id_usuario),
-- tbl_propuesta(id_propuesta), tbl_debate(id_debate).

-- 1. Detenerse ante datos inválidos. Cada contador debe ser cero.
DO $preflight$
DECLARE
    duplicados_propuesta BIGINT;
    duplicados_debate BIGINT;
    votos_sin_ciudadano BIGINT;
    destinos_invalidos BIGINT;
    referencias_invalidas BIGINT;
    valores_voto_invalidos BIGINT;
BEGIN
    SELECT COUNT(*) INTO duplicados_propuesta
    FROM (
        SELECT id_usuario, id_propuesta
        FROM tbl_voto
        WHERE id_usuario IS NOT NULL AND id_propuesta IS NOT NULL
        GROUP BY id_usuario, id_propuesta
        HAVING COUNT(*) > 1
    ) duplicados;

    SELECT COUNT(*) INTO duplicados_debate
    FROM (
        SELECT id_usuario, id_debate
        FROM tbl_voto
        WHERE id_usuario IS NOT NULL AND id_debate IS NOT NULL
        GROUP BY id_usuario, id_debate
        HAVING COUNT(*) > 1
    ) duplicados;

    SELECT COUNT(*) INTO votos_sin_ciudadano
    FROM tbl_voto v
    LEFT JOIN usuario u ON u.id_usuario = v.id_usuario
    LEFT JOIN ciudadano c ON c.id_usuario = v.id_usuario
    WHERE v.id_usuario IS NULL OR u.id_usuario IS NULL OR c.id_usuario IS NULL;

    SELECT COUNT(*) INTO destinos_invalidos
    FROM tbl_voto
    WHERE num_nonnulls(id_propuesta, id_debate) <> 1;

    SELECT COUNT(*) INTO referencias_invalidas
    FROM tbl_voto v
    LEFT JOIN tbl_propuesta p ON p.id_propuesta = v.id_propuesta
    LEFT JOIN tbl_debate d ON d.id_debate = v.id_debate
    WHERE (v.id_propuesta IS NOT NULL AND p.id_propuesta IS NULL)
       OR (v.id_debate IS NOT NULL AND d.id_debate IS NULL);

    SELECT COUNT(*) INTO valores_voto_invalidos
    FROM tbl_voto
    WHERE voto IS NULL;

    RAISE NOTICE 'Votos duplicados por propuesta: %', duplicados_propuesta;
    RAISE NOTICE 'Votos duplicados por debate: %', duplicados_debate;
    RAISE NOTICE 'Votos sin ciudadano existente: %', votos_sin_ciudadano;
    RAISE NOTICE 'Votos con cero o dos destinos: %', destinos_invalidos;
    RAISE NOTICE 'Votos con destino inexistente: %', referencias_invalidas;
    RAISE NOTICE 'Votos sin opción registrada: %', valores_voto_invalidos;

    IF duplicados_propuesta > 0
       OR duplicados_debate > 0
       OR votos_sin_ciudadano > 0
       OR destinos_invalidos > 0
       OR referencias_invalidas > 0
       OR valores_voto_invalidos > 0 THEN
        RAISE EXCEPTION 'Preflight fallido: no aplicar DDL ni modificar votos automáticamente.';
    END IF;
END
$preflight$;

-- 2. Inventario físico. Revisar equivalencias antes de proponer nuevos objetos.
SELECT
    con.conname AS constraint_name,
    con.contype AS constraint_type,
    con.convalidated AS validated,
    pg_get_constraintdef(con.oid) AS definition
FROM pg_constraint con
WHERE con.conrelid = 'tbl_voto'::regclass
ORDER BY con.contype, con.conname;

SELECT
    indexname,
    indexdef
FROM pg_indexes
WHERE schemaname = current_schema()
  AND tablename = 'tbl_voto'
ORDER BY indexname;

SELECT
    column_name,
    is_nullable,
    data_type
FROM information_schema.columns
WHERE table_schema = current_schema()
  AND table_name = 'tbl_voto'
ORDER BY ordinal_position;

-- 3. DDL propuesto, solo después de respaldo restaurado y preflight aprobado.
-- Pausar escritores en todos los nodos y drenar transacciones durante esta ventana.
-- Verificar si existen constraints/índices equivalentes; no duplicarlos.
--
-- ALTER TABLE tbl_voto ALTER COLUMN id_usuario SET NOT NULL;
-- ALTER TABLE tbl_voto ALTER COLUMN voto SET NOT NULL;
--
-- ALTER TABLE tbl_voto
--   ADD CONSTRAINT ck_tbl_voto_un_destino
--   CHECK (num_nonnulls(id_propuesta, id_debate) = 1) NOT VALID;
-- ALTER TABLE tbl_voto
--   VALIDATE CONSTRAINT ck_tbl_voto_un_destino;
--
-- Revisar el inventario de FKs antes de ejecutar. Si falta alguna, agregarla
-- con un nombre propio, validar los datos existentes y luego VALIDATE:
-- ALTER TABLE tbl_voto
--   ADD CONSTRAINT fk_tbl_voto_ciudadano
--   FOREIGN KEY (id_usuario) REFERENCES ciudadano (id_usuario) NOT VALID;
-- ALTER TABLE tbl_voto
--   VALIDATE CONSTRAINT fk_tbl_voto_ciudadano;
-- ALTER TABLE tbl_voto
--   ADD CONSTRAINT fk_tbl_voto_propuesta
--   FOREIGN KEY (id_propuesta) REFERENCES tbl_propuesta (id_propuesta) NOT VALID;
-- ALTER TABLE tbl_voto
--   VALIDATE CONSTRAINT fk_tbl_voto_propuesta;
-- ALTER TABLE tbl_voto
--   ADD CONSTRAINT fk_tbl_voto_debate
--   FOREIGN KEY (id_debate) REFERENCES tbl_debate (id_debate) NOT VALID;
-- ALTER TABLE tbl_voto
--   VALIDATE CONSTRAINT fk_tbl_voto_debate;
--
-- CREATE UNIQUE INDEX CONCURRENTLY uq_voto_usuario_propuesta
--   ON tbl_voto (id_usuario, id_propuesta)
--   WHERE id_propuesta IS NOT NULL;
-- CREATE UNIQUE INDEX CONCURRENTLY uq_voto_usuario_debate
--   ON tbl_voto (id_usuario, id_debate)
--   WHERE id_debate IS NOT NULL;
--
-- CREATE INDEX CONCURRENTLY no puede ejecutarse dentro de una transacción.
-- Mantener los escritores pausados hasta terminar validaciones posteriores.

-- 4. Validación posterior al DDL. Ambas filas deben existir y tener true en
-- indisvalid, indisready e indislive; las definiciones deben coincidir con DDL.
SELECT
    idx.relname AS index_name,
    i.indisvalid AS valid,
    i.indisready AS ready,
    i.indislive AS live,
    pg_get_indexdef(i.indexrelid) AS definition
FROM pg_index i
JOIN pg_class idx ON idx.oid = i.indexrelid
WHERE idx.relname IN (
    'uq_voto_usuario_propuesta',
    'uq_voto_usuario_debate'
)
ORDER BY idx.relname;

SELECT
    con.conname AS constraint_name,
    con.convalidated AS validated,
    pg_get_constraintdef(con.oid) AS definition
FROM pg_constraint con
WHERE con.conrelid = 'tbl_voto'::regclass
  AND con.conname = 'ck_tbl_voto_un_destino';

-- 5. Recuperación propuesta (solo ensayo/cambio aprobado):
-- Si CREATE INDEX CONCURRENTLY falla, mantener writers pausados. Inspeccionar
-- pg_index primero. Retirar únicamente el índice propio inválido, fuera de
-- transacción, y volver a crearlo después de identificar/corregir la causa:
--
-- DROP INDEX CONCURRENTLY IF EXISTS uq_voto_usuario_propuesta;
-- DROP INDEX CONCURRENTLY IF EXISTS uq_voto_usuario_debate;
--
-- Para rollback completo, retirar solamente objetos creados por esta operación:
-- DROP INDEX CONCURRENTLY IF EXISTS uq_voto_usuario_propuesta;
-- DROP INDEX CONCURRENTLY IF EXISTS uq_voto_usuario_debate;
-- ALTER TABLE tbl_voto DROP CONSTRAINT IF EXISTS ck_tbl_voto_un_destino;
-- No revertir NOT NULL ni eliminar/reparar votos sin comparar el estado previo,
-- confirmar que el cambio fue creado por esta operación y obtener aprobación.
