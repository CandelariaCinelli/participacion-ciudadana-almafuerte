-- V2: votación privada y única en debates, con historial de modificaciones.
-- Migración no destructiva: no modifica V1 y no elimina datos. tbl_voto se conserva como tabla legada.

CREATE SEQUENCE participacion_debate_sequence START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE voto_debate_sequence START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE historial_debate_sequence START WITH 1 INCREMENT BY 1;

-- Auditoría de debates (se completa para los debates existentes).
ALTER TABLE tbl_debate ADD COLUMN creado_en TIMESTAMP WITH TIME ZONE;
ALTER TABLE tbl_debate ADD COLUMN id_creado_por BIGINT REFERENCES usuario (id_usuario);
ALTER TABLE tbl_debate ADD COLUMN actualizado_en TIMESTAMP WITH TIME ZONE;
ALTER TABLE tbl_debate ADD COLUMN id_actualizado_por BIGINT REFERENCES usuario (id_usuario);

UPDATE tbl_debate
   SET creado_en = COALESCE(fecha_creacion::timestamptz, CURRENT_TIMESTAMP),
       actualizado_en = COALESCE(fecha_creacion::timestamptz, CURRENT_TIMESTAMP);

ALTER TABLE tbl_debate ALTER COLUMN creado_en SET NOT NULL;
ALTER TABLE tbl_debate ALTER COLUMN actualizado_en SET NOT NULL;

CREATE TABLE historial_debate (
    id BIGINT DEFAULT nextval('historial_debate_sequence') PRIMARY KEY,
    id_debate BIGINT NOT NULL REFERENCES tbl_debate (id_debate) ON DELETE CASCADE,
    fecha_hora TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_responsable BIGINT NOT NULL REFERENCES usuario (id_usuario),
    accion VARCHAR(30) NOT NULL,
    cambios_json VARCHAR(4000) NOT NULL
);
CREATE INDEX idx_historial_debate_debate_fecha
    ON historial_debate (id_debate, fecha_hora);

-- Participación (quién votó) separada del voto (qué se eligió).
CREATE TABLE participacion_debate (
    id BIGINT DEFAULT nextval('participacion_debate_sequence') PRIMARY KEY,
    id_ciudadano BIGINT NOT NULL REFERENCES ciudadano (id_usuario),
    id_debate BIGINT NOT NULL REFERENCES tbl_debate (id_debate),
    fecha_participacion TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_participacion_ciudadano_debate UNIQUE (id_ciudadano, id_debate)
);
CREATE INDEX idx_participacion_debate_debate ON participacion_debate (id_debate);

CREATE TABLE voto_debate (
    id BIGINT DEFAULT nextval('voto_debate_sequence') PRIMARY KEY,
    id_debate BIGINT NOT NULL REFERENCES tbl_debate (id_debate),
    voto VARCHAR(20) NOT NULL,
    CONSTRAINT ck_voto_debate_opcion CHECK (voto IN ('A_FAVOR', 'EN_CONTRA'))
);
CREATE INDEX idx_voto_debate_debate ON voto_debate (id_debate);

-- Copia de los votos existentes al modelo nuevo (sin borrar el origen).
INSERT INTO participacion_debate (id_ciudadano, id_debate, fecha_participacion)
SELECT v.id_usuario, v.id_debate, COALESCE(v.fecha_hora_voto::timestamptz, CURRENT_TIMESTAMP)
  FROM tbl_voto v
  JOIN ciudadano c ON c.id_usuario = v.id_usuario
ON CONFLICT (id_ciudadano, id_debate) DO NOTHING;

-- El orden aleatorio evita correlacionar cada voto con su participación por posición.
INSERT INTO voto_debate (id_debate, voto)
SELECT v.id_debate, v.voto
  FROM tbl_voto v
  JOIN ciudadano c ON c.id_usuario = v.id_usuario
 ORDER BY random();

COMMENT ON TABLE tbl_voto IS
    'LEGADO: modelo anterior de votos de debates (vincula ciudadano y opción). La aplicación ya no la usa. Su eliminación requiere autorización explícita.';
