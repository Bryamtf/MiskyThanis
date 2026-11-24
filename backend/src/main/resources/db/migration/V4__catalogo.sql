-- Búsqueda sin tildes: "limon" encuentra "Limón".
CREATE EXTENSION IF NOT EXISTS unaccent;

-- Listas maestras --------------------------------------------------------------

CREATE TABLE categoria (
    id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre VARCHAR(80)  NOT NULL,
    slug   VARCHAR(100) NOT NULL,
    orden  INT          NOT NULL DEFAULT 0,
    activo BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT categoria_slug_uq UNIQUE (slug)
);
CREATE UNIQUE INDEX categoria_nombre_uq ON categoria (lower(nombre));

CREATE TABLE sabor (
    id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre VARCHAR(80)  NOT NULL,
    slug   VARCHAR(100) NOT NULL,
    activo BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT sabor_slug_uq UNIQUE (slug)
);
CREATE UNIQUE INDEX sabor_nombre_uq ON sabor (lower(nombre));

CREATE TABLE presentacion (
    id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL,
    orden  INT         NOT NULL DEFAULT 0,
    activo BOOLEAN     NOT NULL DEFAULT TRUE
);
CREATE UNIQUE INDEX presentacion_nombre_uq ON presentacion (lower(nombre));

-- Productos --------------------------------------------------------------------

CREATE TABLE producto (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    categoria_id BIGINT       NOT NULL REFERENCES categoria (id),
    nombre       VARCHAR(120) NOT NULL,
    slug         VARCHAR(140) NOT NULL,
    descripcion  TEXT,
    destacado    BOOLEAN      NOT NULL DEFAULT FALSE,
    activo       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT producto_slug_uq UNIQUE (slug)
);
CREATE INDEX producto_categoria_ix ON producto (categoria_id);

CREATE TABLE producto_imagen (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    producto_id BIGINT       NOT NULL REFERENCES producto (id),
    url         VARCHAR(500) NOT NULL,
    public_id   VARCHAR(255) NOT NULL,
    orden       INT          NOT NULL DEFAULT 0
);
CREATE INDEX producto_imagen_producto_ix ON producto_imagen (producto_id, orden);

-- Una variante es lo que realmente se vende: producto + sabor + presentación, con precio y stock.
-- El stock solo cambia con movimientos (tabla movimiento_stock); nunca se edita directo.
CREATE TABLE variante (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    producto_id     BIGINT        NOT NULL REFERENCES producto (id),
    sabor_id        BIGINT        REFERENCES sabor (id),
    presentacion_id BIGINT        REFERENCES presentacion (id),
    sku             VARCHAR(60)   NOT NULL,
    precio          NUMERIC(10, 2) NOT NULL,
    stock           INT           NOT NULL DEFAULT 0,
    stock_minimo    INT           NOT NULL DEFAULT 0,
    version         BIGINT        NOT NULL DEFAULT 0, -- evita que dos cambios simultáneos descuadren el stock
    activo          BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT variante_sku_uq UNIQUE (sku),
    CONSTRAINT variante_precio_ck CHECK (precio > 0),
    CONSTRAINT variante_stock_ck CHECK (stock >= 0),
    CONSTRAINT variante_stock_minimo_ck CHECK (stock_minimo >= 0),
    -- NULLS NOT DISTINCT: sin esto Postgres dejaría repetir "producto sin sabor ni presentación".
    CONSTRAINT variante_combinacion_uq UNIQUE NULLS NOT DISTINCT (producto_id, sabor_id, presentacion_id)
);
CREATE INDEX variante_producto_ix ON variante (producto_id);
