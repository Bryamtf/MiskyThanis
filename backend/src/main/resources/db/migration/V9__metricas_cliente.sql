-- Métricas de compra por cliente. Solo cuentan los pedidos ENTREGADOS, en la fecha en que se
-- entregaron. Es una vista (no una tabla): siempre está al día y no hay que mantenerla.
--   frecuencia_dias: promedio de días entre entregas = (última - primera) / (entregas - 1);
--                    vacío con menos de 2 entregas.
--   dias_sin_comprar: días (en hora de Lima) desde la última entrega; vacío si nunca compró.
--   dormido: compra seguido (2+ entregas) y lleva más del doble de su frecuencia sin pedir.
CREATE VIEW v_metricas_cliente AS
SELECT m.cliente_id,
       m.pedidos_entregados,
       m.total_gastado,
       m.ticket_promedio,
       m.primera_compra_at,
       m.ultima_compra_at,
       m.frecuencia_dias,
       m.dias_sin_comprar,
       (m.frecuencia_dias IS NOT NULL AND m.dias_sin_comprar > 2 * m.frecuencia_dias) AS dormido
FROM (
    SELECT c.id                                    AS cliente_id,
           count(p.id)::int                        AS pedidos_entregados,
           coalesce(sum(p.total), 0)::numeric(12, 2) AS total_gastado,
           round(avg(p.total), 2)                  AS ticket_promedio,
           min(p.entregado_at)                     AS primera_compra_at,
           max(p.entregado_at)                     AS ultima_compra_at,
           CASE WHEN count(p.id) >= 2 THEN
               round((extract(epoch FROM max(p.entregado_at) - min(p.entregado_at)) / 86400
                      / (count(p.id) - 1))::numeric, 1)
           END                                     AS frecuencia_dias,
           ((now() AT TIME ZONE 'America/Lima')::date
               - (max(p.entregado_at) AT TIME ZONE 'America/Lima')::date) AS dias_sin_comprar
    FROM cliente c
    LEFT JOIN pedido p ON p.cliente_id = c.id AND p.estado = 'ENTREGADO'
    GROUP BY c.id
) m;

-- Para el dashboard: ventas por fecha de entrega.
CREATE INDEX pedido_entregado_ix ON pedido (entregado_at) WHERE estado = 'ENTREGADO';
