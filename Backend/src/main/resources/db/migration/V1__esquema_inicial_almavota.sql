CREATE SEQUENCE usuario_sequence START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE propuesta_sequence START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE debate_sequence START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE contenido_sequence START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE voto_sequence START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE participacion_sequence START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE voto_propuesta_sequence START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE historial_verificacion_sequence START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE historial_propuesta_sequence START WITH 1 INCREMENT BY 1;

CREATE TABLE usuario (
    id_usuario BIGINT DEFAULT nextval('usuario_sequence') PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    rol VARCHAR(255) NOT NULL,
    CONSTRAINT ck_usuario_rol CHECK (rol IN ('CIUDADANO', 'ADMINISTRADOR', 'AUDITOR'))
);

CREATE TABLE administrador (
    id_usuario BIGINT PRIMARY KEY REFERENCES usuario (id_usuario) ON DELETE CASCADE
);

CREATE TABLE auditor (
    id_usuario BIGINT PRIMARY KEY REFERENCES usuario (id_usuario) ON DELETE CASCADE
);

CREATE TABLE ciudadano (
    id_usuario BIGINT PRIMARY KEY REFERENCES usuario (id_usuario) ON DELETE CASCADE,
    dni VARCHAR(20) UNIQUE,
    estado_verificacion VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    fecha_registro TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_resolucion TIMESTAMP WITH TIME ZONE,
    id_administrador_resolucion BIGINT REFERENCES administrador (id_usuario),
    motivo_rechazo VARCHAR(500),
    CONSTRAINT ck_ciudadano_estado_verificacion
        CHECK (estado_verificacion IN ('PENDIENTE', 'VERIFICADO', 'RECHAZADO')),
    CONSTRAINT ck_ciudadano_resolucion
        CHECK (
            (estado_verificacion = 'PENDIENTE' AND fecha_resolucion IS NULL)
            OR (estado_verificacion <> 'PENDIENTE' AND fecha_resolucion IS NOT NULL)
        )
);
CREATE INDEX idx_ciudadano_estado_verificacion ON ciudadano (estado_verificacion);

CREATE TABLE tbl_propuesta (
    id_propuesta BIGINT DEFAULT nextval('propuesta_sequence') PRIMARY KEY,
    titulo VARCHAR(255) NOT NULL,
    descripcion VARCHAR(2000),
    fecha_creacion DATE,
    estado VARCHAR(20) NOT NULL,
    categoria VARCHAR(30) NOT NULL,
    creado_en TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_creado_por BIGINT REFERENCES usuario (id_usuario) ON DELETE SET NULL,
    actualizado_en TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_actualizado_por BIGINT REFERENCES usuario (id_usuario) ON DELETE SET NULL
);

CREATE TABLE propuesta_imagenes (
    id_propuesta BIGINT NOT NULL REFERENCES tbl_propuesta (id_propuesta) ON DELETE CASCADE,
    url_imagen VARCHAR(500) NOT NULL,
    PRIMARY KEY (id_propuesta, url_imagen)
);

CREATE TABLE tbl_debate (
    id_debate BIGINT DEFAULT nextval('debate_sequence') PRIMARY KEY,
    titulo VARCHAR(255),
    descripcion VARCHAR(500),
    fecha_creacion TIMESTAMP,
    estado VARCHAR(255)
);

CREATE TABLE debate_imagenes (
    id_debate BIGINT NOT NULL REFERENCES tbl_debate (id_debate) ON DELETE CASCADE,
    url_imagen VARCHAR(500) NOT NULL,
    PRIMARY KEY (id_debate, url_imagen)
);

CREATE TABLE tbl_comentario (
    id_comentario BIGINT DEFAULT nextval('contenido_sequence') PRIMARY KEY,
    contenido VARCHAR(255),
    fecha TIMESTAMP,
    tipo_contenido VARCHAR(255),
    id_contenido BIGINT,
    id_ciudadano BIGINT REFERENCES ciudadano (id_usuario) ON DELETE SET NULL
);
CREATE INDEX idx_comentario_contenido ON tbl_comentario (tipo_contenido, id_contenido);

CREATE TABLE tbl_voto (
    id_voto BIGINT DEFAULT nextval('voto_sequence') PRIMARY KEY,
    voto VARCHAR(255) NOT NULL,
    fecha_hora_voto TIMESTAMP,
    id_usuario BIGINT NOT NULL REFERENCES usuario (id_usuario),
    id_debate BIGINT NOT NULL REFERENCES tbl_debate (id_debate),
    CONSTRAINT ck_tbl_voto_debate_opcion CHECK (voto IN ('A_FAVOR', 'EN_CONTRA'))
);
CREATE UNIQUE INDEX uq_voto_usuario_debate ON tbl_voto (id_usuario, id_debate);
CREATE INDEX idx_voto_debate ON tbl_voto (id_debate);

CREATE TABLE participacion (
    id BIGINT DEFAULT nextval('participacion_sequence') PRIMARY KEY,
    id_ciudadano BIGINT NOT NULL REFERENCES ciudadano (id_usuario),
    id_propuesta BIGINT NOT NULL REFERENCES tbl_propuesta (id_propuesta),
    fecha_participacion TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_participacion_ciudadano_propuesta UNIQUE (id_ciudadano, id_propuesta)
);
CREATE INDEX idx_participacion_propuesta ON participacion (id_propuesta);

CREATE TABLE voto_propuesta (
    id BIGINT DEFAULT nextval('voto_propuesta_sequence') PRIMARY KEY,
    id_propuesta BIGINT NOT NULL REFERENCES tbl_propuesta (id_propuesta),
    voto VARCHAR(20) NOT NULL,
    CONSTRAINT ck_voto_propuesta_opcion CHECK (voto IN ('A_FAVOR', 'EN_CONTRA'))
);
CREATE INDEX idx_voto_propuesta_propuesta ON voto_propuesta (id_propuesta);

CREATE TABLE historial_verificacion (
    id BIGINT DEFAULT nextval('historial_verificacion_sequence') PRIMARY KEY,
    id_ciudadano BIGINT NOT NULL REFERENCES ciudadano (id_usuario) ON DELETE CASCADE,
    estado_anterior VARCHAR(20) NOT NULL,
    estado_nuevo VARCHAR(20) NOT NULL,
    id_administrador BIGINT NOT NULL REFERENCES administrador (id_usuario),
    fecha_resolucion TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    motivo VARCHAR(500),
    CONSTRAINT ck_historial_verificacion_estados
        CHECK (
            estado_anterior IN ('PENDIENTE', 'VERIFICADO', 'RECHAZADO')
            AND estado_nuevo IN ('VERIFICADO', 'RECHAZADO')
        )
);
CREATE INDEX idx_historial_verificacion_ciudadano_fecha
    ON historial_verificacion (id_ciudadano, fecha_resolucion);

CREATE TABLE historial_propuesta (
    id BIGINT DEFAULT nextval('historial_propuesta_sequence') PRIMARY KEY,
    id_propuesta BIGINT NOT NULL REFERENCES tbl_propuesta (id_propuesta) ON DELETE CASCADE,
    fecha_hora TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_responsable BIGINT NOT NULL REFERENCES usuario (id_usuario),
    accion VARCHAR(30) NOT NULL,
    cambios_json VARCHAR(4000) NOT NULL
);
CREATE INDEX idx_historial_propuesta_propuesta_fecha
    ON historial_propuesta (id_propuesta, fecha_hora);

CREATE TABLE propuesta_adjuntos (
    id_adjunto BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    id_propuesta BIGINT NOT NULL REFERENCES tbl_propuesta (id_propuesta) ON DELETE CASCADE,
    nombre_archivo VARCHAR(255) NOT NULL,
    nombre_almacenamiento VARCHAR(80) NOT NULL UNIQUE,
    tipo_mime VARCHAR(100) NOT NULL,
    tamano_bytes BIGINT NOT NULL,
    CONSTRAINT ck_propuesta_adjunto_tamano CHECK (tamano_bytes > 0 AND tamano_bytes <= 10485760)
);
CREATE INDEX idx_propuesta_adjuntos_propuesta ON propuesta_adjuntos (id_propuesta);

CREATE TABLE tbl_dispositivo_push (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    token VARCHAR(255) NOT NULL UNIQUE,
    creado_en TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
