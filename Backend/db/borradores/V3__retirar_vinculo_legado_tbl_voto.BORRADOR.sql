-- BORRADOR NO EJECUTABLE POR LA APLICACIÓN. Fuera de src/main/resources/db/migration.
-- Propuesta de retiro del vínculo histórico ciudadano-opción en tbl_voto (ver docs/qa/TBL_VOTO_DECISION.md).
--
-- Precondiciones (deben verificarse fuera de esta migración y registrarse en el acta de cambio):
--   1) Respaldo cifrado de tbl_voto almacenado fuera de la base de datos y restauración probada.
--   2) Recuento por debate y opción de tbl_voto conciliado con voto_debate.
--   3) Autorización explícita del responsable del sistema.
--
-- Efecto: conserva las filas (debate, opción) de tbl_voto para trazabilidad del periodo de respaldo,
-- pero elimina la columna que identifica al ciudadano. La eliminación de tbl_voto queda para una
-- migración posterior (V4) y requiere una decisión separada.

BEGIN;

ALTER TABLE tbl_voto DROP CONSTRAINT IF EXISTS tbl_voto_id_usuario_fkey;
DROP INDEX IF EXISTS uq_voto_usuario_debate;

ALTER TABLE tbl_voto ALTER COLUMN id_usuario DROP NOT NULL;

UPDATE tbl_voto SET id_usuario = NULL;

COMMENT ON COLUMN tbl_voto.id_usuario IS
    'Vínculo con el ciudadano retirado en V3. Columna conservada vacía durante el periodo de respaldo.';

COMMIT;
