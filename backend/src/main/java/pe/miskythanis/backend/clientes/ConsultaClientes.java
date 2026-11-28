package pe.miskythanis.backend.clientes;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import pe.miskythanis.backend.clientes.VistasClientes.MetricasVista;
import pe.miskythanis.backend.clientes.VistasClientes.OrdenClientes;

/**
 * Lista de clientes con sus métricas (vista {@code v_metricas_cliente}). Es SQL directo
 * porque une la tabla con la vista y el orden cambia según lo que elija el admin.
 */
@Component
class ConsultaClientes {

	/** Una fila de la lista: el cliente y sus métricas. */
	record Fila(
			Long id,
			String telefono,
			String nombre,
			Long distritoId,
			Long usuarioId,
			Long usuarioPendienteId,
			OffsetDateTime ultimoPedidoEn,
			OffsetDateTime creadoEn,
			MetricasVista metricas) {
	}

	private static final String COLUMNAS = """
			c.id, c.telefono, c.nombre, c.distrito_id, c.usuario_id, c.usuario_pendiente_id,
			c.ultimo_pedido_at, c.created_at,
			m.pedidos_entregados, m.total_gastado, m.ticket_promedio, m.primera_compra_at,
			m.ultima_compra_at, m.frecuencia_dias, m.dias_sin_comprar, m.dormido
			""";

	private static final String FILTRO = """
			FROM cliente c JOIN v_metricas_cliente m ON m.cliente_id = c.id
			WHERE (:q = '' OR c.telefono LIKE :patron OR lower(c.nombre) LIKE lower(:patron))
			  AND (:soloDormidos = false OR m.dormido)
			""";

	private final NamedParameterJdbcTemplate jdbc;

	ConsultaClientes(NamedParameterJdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	List<Fila> buscar(String q, OrdenClientes orden, boolean soloDormidos, int pagina, int tamano) {
		var parametros = parametros(q, soloDormidos);
		parametros.put("limite", tamano);
		parametros.put("desde", (long) pagina * tamano);
		var sql = "SELECT " + COLUMNAS + FILTRO + "ORDER BY " + ordenSql(orden) + ", c.id DESC "
				+ "LIMIT :limite OFFSET :desde";
		return jdbc.query(sql, parametros, (rs, n) -> fila(rs));
	}

	long contar(String q, boolean soloDormidos) {
		var total = jdbc.queryForObject("SELECT count(*) " + FILTRO, parametros(q, soloDormidos), Long.class);
		return total == null ? 0 : total;
	}

	Optional<MetricasVista> metricas(Long clienteId) {
		return jdbc.query("SELECT " + COLUMNAS + "FROM cliente c JOIN v_metricas_cliente m ON m.cliente_id = c.id "
				+ "WHERE c.id = :id", Map.of("id", clienteId), (rs, n) -> metricas(rs)).stream().findFirst();
	}

	/** Columnas fijas según el orden elegido: nunca se arma SQL con texto del usuario. */
	private static String ordenSql(OrdenClientes orden) {
		return switch (orden) {
			case ULTIMO_PEDIDO -> "c.ultimo_pedido_at DESC NULLS LAST";
			case GASTO -> "m.total_gastado DESC";
			case PEDIDOS -> "m.pedidos_entregados DESC";
			case FRECUENCIA -> "m.frecuencia_dias ASC NULLS LAST"; // los que compran más seguido primero
		};
	}

	private static java.util.HashMap<String, Object> parametros(String q, boolean soloDormidos) {
		var parametros = new java.util.HashMap<String, Object>();
		parametros.put("q", q);
		parametros.put("patron", "%" + q + "%");
		parametros.put("soloDormidos", soloDormidos);
		return parametros;
	}

	private static Fila fila(ResultSet rs) throws SQLException {
		return new Fila(rs.getLong("id"), rs.getString("telefono"), rs.getString("nombre"),
				rs.getObject("distrito_id", Long.class), rs.getObject("usuario_id", Long.class),
				rs.getObject("usuario_pendiente_id", Long.class),
				rs.getObject("ultimo_pedido_at", OffsetDateTime.class), rs.getObject("created_at", OffsetDateTime.class),
				metricas(rs));
	}

	private static MetricasVista metricas(ResultSet rs) throws SQLException {
		return new MetricasVista(rs.getInt("pedidos_entregados"), rs.getBigDecimal("total_gastado"),
				rs.getBigDecimal("ticket_promedio"), rs.getObject("primera_compra_at", OffsetDateTime.class),
				rs.getObject("ultima_compra_at", OffsetDateTime.class), (BigDecimal) rs.getBigDecimal("frecuencia_dias"),
				rs.getObject("dias_sin_comprar", Integer.class), rs.getBoolean("dormido"));
	}

}
