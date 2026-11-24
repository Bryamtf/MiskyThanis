-- Configuración de la tienda como pares clave -> valor.
-- Los valores se guardan como texto; el módulo `configuracion` los convierte a su tipo.
CREATE TABLE configuracion (
    clave      VARCHAR(60) PRIMARY KEY,
    valor      TEXT        NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO configuracion (clave, valor) VALUES
    -- Celular de la tienda que recibe los pedidos por WhatsApp (+519XXXXXXXX). Lo define el admin.
    ('whatsapp_tienda', ''),
    -- AUTOMATICO: manda el horario. ABIERTA / CERRADA: el admin fuerza el estado.
    ('modo_tienda', 'AUTOMATICO'),
    -- Tramos por día en hora de Lima; un día sin tramos está cerrado. Valor inicial de ejemplo.
    ('horario', '{"lun":[{"desde":"09:00","hasta":"20:00"}],"mar":[{"desde":"09:00","hasta":"20:00"}],"mie":[{"desde":"09:00","hasta":"20:00"}],"jue":[{"desde":"09:00","hasta":"20:00"}],"vie":[{"desde":"09:00","hasta":"20:00"}],"sab":[{"desde":"09:00","hasta":"20:00"}],"dom":[]}'),
    -- Monto mínimo del pedido en soles (0 = sin mínimo).
    ('pedido_minimo', '0.00'),
    -- Horas tras las cuales un pedido PENDIENTE se cancela solo.
    ('horas_expiracion_pendiente', '24');
