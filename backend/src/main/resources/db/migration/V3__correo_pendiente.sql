-- Cola de correos salientes. Se inserta en la misma transacción que la acción que lo origina
-- (si la acción falla, el correo no se envía) y una tarea programada los envía.
CREATE TABLE correo_pendiente (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    destinatario       VARCHAR(254) NOT NULL,
    plantilla          VARCHAR(50)  NOT NULL,
    -- Datos para la plantilla. Se vacían al enviarse, porque pueden contener enlaces con tokens.
    datos              JSONB        NOT NULL DEFAULT '{}',
    estado             VARCHAR(20)  NOT NULL DEFAULT 'PENDIENTE',
    intentos           INT          NOT NULL DEFAULT 0,
    ultimo_error       TEXT,
    proximo_intento_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    enviado_at         TIMESTAMPTZ,
    CONSTRAINT correo_pendiente_estado_ck CHECK (estado IN ('PENDIENTE', 'ENVIADO', 'FALLIDO'))
);

CREATE INDEX correo_pendiente_cola_ix ON correo_pendiente (proximo_intento_at) WHERE estado = 'PENDIENTE';
