-- Cuentas de acceso (admin y clientes registrados).
CREATE TABLE usuario (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre              VARCHAR(100) NOT NULL,
    email               VARCHAR(254) NOT NULL,
    password_hash       VARCHAR(100) NOT NULL,
    rol                 VARCHAR(20)  NOT NULL,
    email_verificado_at TIMESTAMPTZ,
    intentos_fallidos   INT          NOT NULL DEFAULT 0,
    bloqueado_hasta     TIMESTAMPTZ,
    activo              BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT usuario_rol_ck CHECK (rol IN ('ADMIN', 'CLIENTE')),
    CONSTRAINT usuario_email_minusculas_ck CHECK (email = lower(email))
);

-- Único sin importar mayúsculas (además el CHECK obliga a guardarlo en minúsculas).
CREATE UNIQUE INDEX usuario_email_uq ON usuario (lower(email));

-- Tokens de un solo uso. Solo se guarda el hash SHA-256; el token real viaja en el correo o la cookie.
CREATE TABLE token_usuario (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario_id BIGINT      NOT NULL REFERENCES usuario (id),
    tipo       VARCHAR(30) NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    expira_at  TIMESTAMPTZ NOT NULL,
    usado_at   TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT token_usuario_tipo_ck CHECK (tipo IN ('VERIFICACION_EMAIL', 'RESET_PASSWORD', 'REFRESH')),
    CONSTRAINT token_usuario_hash_uq UNIQUE (token_hash)
);

CREATE INDEX token_usuario_usuario_tipo_ix ON token_usuario (usuario_id, tipo) WHERE usado_at IS NULL;
CREATE INDEX token_usuario_expira_ix ON token_usuario (expira_at);
