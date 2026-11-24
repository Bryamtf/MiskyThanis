-- Historial de todo cambio de stock. Nunca se edita ni se borra.
-- pedido_id todavía no tiene FK: la tabla pedido llega en la etapa 4 y ahí se agrega.
CREATE TABLE movimiento_stock (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    variante_id      BIGINT       NOT NULL REFERENCES variante (id),
    tipo             VARCHAR(20)  NOT NULL,
    cantidad         INT          NOT NULL, -- positivo suma, negativo resta
    stock_resultante INT          NOT NULL, -- stock de la variante después del movimiento
    pedido_id        BIGINT,
    usuario_id       BIGINT       REFERENCES usuario (id),
    nota             VARCHAR(300),
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT movimiento_stock_tipo_ck
        CHECK (tipo IN ('ENTRADA', 'SALIDA_PEDIDO', 'DEVOLUCION', 'AJUSTE', 'MERMA')),
    CONSTRAINT movimiento_stock_cantidad_ck CHECK (cantidad <> 0),
    CONSTRAINT movimiento_stock_resultante_ck CHECK (stock_resultante >= 0)
);
CREATE INDEX movimiento_stock_variante_ix ON movimiento_stock (variante_id, created_at DESC);
CREATE INDEX movimiento_stock_pedido_ix ON movimiento_stock (pedido_id) WHERE pedido_id IS NOT NULL;
