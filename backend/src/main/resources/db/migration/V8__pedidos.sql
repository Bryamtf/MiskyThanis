-- Número correlativo del código visible YG-000042. Puede saltarse números si un intento falla.
CREATE SEQUENCE pedido_codigo_seq START 1;

CREATE TABLE pedido (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo             VARCHAR(12)    NOT NULL,
    token_seguimiento  VARCHAR(64)    NOT NULL,
    cliente_id         BIGINT         NOT NULL REFERENCES cliente (id),
    usuario_id         BIGINT         REFERENCES usuario (id), -- quién lo hizo con sesión; vacío si fue invitado
    -- Copia de los datos de contacto del momento del pedido (nunca cambian al editar al cliente).
    nombre_contacto    VARCHAR(100)   NOT NULL,
    telefono_contacto  VARCHAR(12)    NOT NULL,
    email_contacto     VARCHAR(254),
    distrito_id        BIGINT         NOT NULL REFERENCES distrito (id),
    direccion          VARCHAR(200),
    referencia         VARCHAR(200),
    nota               VARCHAR(500),
    estado             VARCHAR(20)    NOT NULL,
    subtotal           NUMERIC(10, 2) NOT NULL,
    total              NUMERIC(10, 2) NOT NULL,
    ip_origen          VARCHAR(45),
    confirmado_at      TIMESTAMPTZ,
    en_camino_at       TIMESTAMPTZ,
    entregado_at       TIMESTAMPTZ,
    cancelado_at       TIMESTAMPTZ,
    cancelado_por      VARCHAR(10),
    motivo_cancelacion VARCHAR(300),
    created_at         TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT pedido_codigo_uq UNIQUE (codigo),
    CONSTRAINT pedido_token_uq UNIQUE (token_seguimiento),
    CONSTRAINT pedido_estado_ck
        CHECK (estado IN ('PENDIENTE', 'CONFIRMADO', 'EN_CAMINO', 'ENTREGADO', 'CANCELADO')),
    CONSTRAINT pedido_cancelado_por_ck CHECK (cancelado_por IN ('CLIENTE', 'ADMIN', 'SISTEMA')),
    CONSTRAINT pedido_montos_ck CHECK (subtotal >= 0 AND total >= 0)
);
CREATE INDEX pedido_estado_creado_ix ON pedido (estado, created_at);
CREATE INDEX pedido_creado_ix ON pedido (created_at DESC);
CREATE INDEX pedido_cliente_ix ON pedido (cliente_id, created_at DESC);
CREATE INDEX pedido_usuario_ix ON pedido (usuario_id, created_at DESC) WHERE usuario_id IS NOT NULL;

-- Nombre y precio son copias del momento del pedido.
CREATE TABLE pedido_item (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    pedido_id            BIGINT         NOT NULL REFERENCES pedido (id),
    variante_id          BIGINT         NOT NULL REFERENCES variante (id),
    nombre_producto      VARCHAR(120)   NOT NULL,
    descripcion_variante VARCHAR(170)   NOT NULL DEFAULT '',
    precio_unitario      NUMERIC(10, 2) NOT NULL,
    cantidad             INT            NOT NULL,
    subtotal             NUMERIC(10, 2) NOT NULL,
    CONSTRAINT pedido_item_cantidad_ck CHECK (cantidad > 0),
    CONSTRAINT pedido_item_variante_uq UNIQUE (pedido_id, variante_id)
);

CREATE TABLE pedido_historial (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    pedido_id       BIGINT       NOT NULL REFERENCES pedido (id),
    estado_anterior VARCHAR(20), -- vacío al crearse
    estado_nuevo    VARCHAR(20)  NOT NULL,
    usuario_id      BIGINT       REFERENCES usuario (id), -- vacío si lo hizo el sistema o el cliente sin sesión
    nota            VARCHAR(300),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX pedido_historial_pedido_ix ON pedido_historial (pedido_id, created_at);

-- Pendiente desde la etapa 3: ahora que existe la tabla pedido.
ALTER TABLE movimiento_stock
    ADD CONSTRAINT movimiento_stock_pedido_fk FOREIGN KEY (pedido_id) REFERENCES pedido (id);
