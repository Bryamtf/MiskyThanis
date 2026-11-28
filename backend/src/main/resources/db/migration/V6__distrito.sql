-- Distritos donde se entrega. Lista cerrada que elige el cliente en el checkout.
-- Más adelante se le agrega costo_delivery (fase 3).
CREATE TABLE distrito (
    id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL,
    activo BOOLEAN     NOT NULL DEFAULT TRUE
);
CREATE UNIQUE INDEX distrito_nombre_uq ON distrito (lower(nombre));

INSERT INTO distrito (nombre) VALUES
    ('Chiclayo'),
    ('José Leonardo Ortiz'),
    ('La Victoria');
