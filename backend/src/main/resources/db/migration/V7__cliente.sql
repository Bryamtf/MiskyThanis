-- Una persona identificada por su celular: todo pedido llega por WhatsApp desde ese número.
-- usuario_id: la cuenta enlazada (vacío si es invitado).
-- usuario_pendiente_id: cuenta que se registró con el celular de este invitado y espera que el
--   admin confirme su primer pedido con sesión para unir el historial.
CREATE TABLE cliente (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    telefono             VARCHAR(12)  NOT NULL,
    nombre               VARCHAR(100) NOT NULL,
    usuario_id           BIGINT       REFERENCES usuario (id),
    usuario_pendiente_id BIGINT       REFERENCES usuario (id),
    distrito_id          BIGINT       REFERENCES distrito (id),
    direccion            VARCHAR(200),
    referencia           VARCHAR(200),
    ultimo_pedido_at     TIMESTAMPTZ,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT cliente_telefono_uq UNIQUE (telefono),
    CONSTRAINT cliente_telefono_ck CHECK (telefono ~ '^\+519[0-9]{8}$'),
    CONSTRAINT cliente_usuario_uq UNIQUE (usuario_id),
    CONSTRAINT cliente_usuario_pendiente_uq UNIQUE (usuario_pendiente_id),
    CONSTRAINT cliente_un_solo_enlace_ck CHECK (usuario_id IS NULL OR usuario_pendiente_id IS NULL)
);
CREATE INDEX cliente_ultimo_pedido_ix ON cliente (ultimo_pedido_at DESC NULLS LAST);
