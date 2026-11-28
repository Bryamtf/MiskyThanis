package pe.miskythanis.backend.pedidos;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.miskythanis.backend.catalogo.CatalogoConsultas;
import pe.miskythanis.backend.comun.PropiedadesApp;
import pe.miskythanis.backend.configuracion.ConfiguracionTienda;
import pe.miskythanis.backend.configuracion.EstadoTienda;
import pe.miskythanis.backend.pedidos.VistasPedidos.FiltroPedidos;
import pe.miskythanis.backend.pedidos.VistasPedidos.PedidoResumenAdmin;
import pe.miskythanis.backend.stock.Inventario;
import pe.miskythanis.backend.stock.VistasStock.StockBajo;

/**
 * Resumen del panel ({@code GET /admin/dashboard}): lo mismo para la computadora y para
 * la pestaña "Hoy" del celular. Las ventas son solo pedidos ENTREGADOS, en el día (hora
 * de Lima) en que se entregaron.
 */
@Service
@Transactional(readOnly = true)
public class Dashboard {

	/** Días del gráfico de ventas, terminando hoy. */
	static final int DIAS_VENTAS = 7;

	/** Ventana de los sabores más vendidos. */
	static final int DIAS_SABORES = 30;

	static final int TOP_SABORES = 5;
	static final int PENDIENTES_A_MOSTRAR = 5;

	private static final String[] DIAS = { "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom" };

	private final NamedParameterJdbcTemplate jdbc;
	private final AdminPedidos pedidos;
	private final Inventario inventario;
	private final CatalogoConsultas catalogo;
	private final ConfiguracionTienda configuracion;
	private final PropiedadesApp app;
	private final Clock reloj;

	Dashboard(NamedParameterJdbcTemplate jdbc, AdminPedidos pedidos, Inventario inventario, CatalogoConsultas catalogo,
			ConfiguracionTienda configuracion, PropiedadesApp app, Clock reloj) {
		this.jdbc = jdbc;
		this.pedidos = pedidos;
		this.inventario = inventario;
		this.catalogo = catalogo;
		this.configuracion = configuracion;
		this.app = app;
		this.reloj = reloj;
	}

	/** Ventas de un día: pedidos entregados ese día y su total. */
	public record VentaDia(LocalDate fecha, String etiqueta, int pedidos, BigDecimal total) {
	}

	public record SaborVendido(String sabor, int unidades) {
	}

	/**
	 * @param pedidosHoy        creados hoy, sin contar los cancelados
	 * @param ventasSemana      total entregado en los últimos 7 días (hoy incluido)
	 * @param pendientes        los {@value #PENDIENTES_A_MOSTRAR} más antiguos por confirmar
	 * @param horasExpiracion   a las cuántas horas se cancelan solos los pendientes
	 */
	public record DashboardVista(
			EstadoTienda tienda,
			int pedidosHoy,
			int porConfirmar,
			int enCamino,
			BigDecimal ventasSemana,
			int entregadosSemana,
			List<VentaDia> ventasPorDia,
			List<PedidoResumenAdmin> pendientes,
			int horasExpiracion,
			List<StockBajo> stockBajo,
			List<SaborVendido> saboresMasVendidos) {
	}

	public DashboardVista resumen() {
		var zona = app.zona();
		var hoy = ZonedDateTime.now(reloj).withZoneSameInstant(zona).toLocalDate();
		var inicioHoy = hoy.atStartOfDay(zona).toOffsetDateTime();
		var primerDia = hoy.minusDays(DIAS_VENTAS - 1L);

		var porEstado = contarPorEstado();
		var ventas = ventasPorDia(primerDia, hoy, zona.getId());
		var ventasSemana = ventas.stream().map(VentaDia::total).reduce(BigDecimal.ZERO, BigDecimal::add);
		var entregadosSemana = ventas.stream().mapToInt(VentaDia::pedidos).sum();
		var pendientes = pedidos.listar(new FiltroPedidos(EstadoPedido.PENDIENTE, null, null, null, null), 0,
				PENDIENTES_A_MOSTRAR).contenido();

		return new DashboardVista(configuracion.estadoActual(), pedidosDesde(inicioHoy),
				porEstado.getOrDefault(EstadoPedido.PENDIENTE.name(), 0),
				porEstado.getOrDefault(EstadoPedido.EN_CAMINO.name(), 0), ventasSemana, entregadosSemana, ventas,
				pendientes, configuracion.ajustes().horasExpiracionPendiente(), inventario.stockBajo(),
				saboresMasVendidos(OffsetDateTime.now(reloj).minusDays(DIAS_SABORES)));
	}

	// --- Consultas ----------------------------------------------------------------

	private Map<String, Integer> contarPorEstado() {
		var conteo = new HashMap<String, Integer>();
		jdbc.query("SELECT estado, count(*) AS n FROM pedido WHERE estado IN ('PENDIENTE', 'EN_CAMINO') GROUP BY estado",
				rs -> {
					conteo.put(rs.getString("estado"), rs.getInt("n"));
				});
		return conteo;
	}

	private int pedidosDesde(OffsetDateTime inicio) {
		var n = jdbc.queryForObject("SELECT count(*) FROM pedido WHERE created_at >= :inicio AND estado <> 'CANCELADO'",
				Map.of("inicio", inicio), Integer.class);
		return n == null ? 0 : n;
	}

	/** Un elemento por día, también los días sin ventas (en 0), del más antiguo a hoy. */
	private List<VentaDia> ventasPorDia(LocalDate primerDia, LocalDate hoy, String zona) {
		var porDia = new HashMap<LocalDate, VentaDia>();
		jdbc.query("""
				SELECT (entregado_at AT TIME ZONE :zona)::date AS dia, count(*) AS pedidos, sum(total) AS total
				FROM pedido
				WHERE estado = 'ENTREGADO' AND entregado_at >= :desde
				GROUP BY dia""",
				Map.of("zona", zona, "desde", primerDia.atStartOfDay(app.zona()).toOffsetDateTime()), rs -> {
					var dia = rs.getObject("dia", LocalDate.class);
					porDia.put(dia, new VentaDia(dia, etiqueta(dia), rs.getInt("pedidos"), rs.getBigDecimal("total")));
				});
		var dias = new ArrayList<VentaDia>(DIAS_VENTAS);
		for (var dia = primerDia; !dia.isAfter(hoy); dia = dia.plusDays(1)) {
			dias.add(porDia.getOrDefault(dia, new VentaDia(dia, etiqueta(dia), 0, BigDecimal.ZERO.setScale(2))));
		}
		return dias;
	}

	/** Unidades entregadas por sabor. Las variantes sin sabor (un pack surtido) no cuentan. */
	private List<SaborVendido> saboresMasVendidos(OffsetDateTime desde) {
		var porVariante = new LinkedHashMap<Long, Integer>();
		jdbc.query("""
				SELECT i.variante_id, sum(i.cantidad) AS unidades
				FROM pedido_item i JOIN pedido p ON p.id = i.pedido_id
				WHERE p.estado = 'ENTREGADO' AND p.entregado_at >= :desde
				GROUP BY i.variante_id""", Map.of("desde", desde), rs -> {
					porVariante.put(rs.getLong("variante_id"), rs.getInt("unidades"));
				});
		var info = catalogo.variantes(porVariante.keySet());
		var porSabor = new HashMap<String, Integer>();
		porVariante.forEach((id, unidades) -> {
			var variante = info.get(id);
			if (variante != null && variante.sabor() != null) {
				porSabor.merge(variante.sabor(), unidades, Integer::sum);
			}
		});
		return porSabor.entrySet().stream()
				.map(e -> new SaborVendido(e.getKey(), e.getValue()))
				.sorted(Comparator.comparingInt(SaborVendido::unidades).reversed()
						.thenComparing(SaborVendido::sabor))
				.limit(TOP_SABORES)
				.toList();
	}

	/** "Vie 28". */
	static String etiqueta(LocalDate dia) {
		return DIAS[dia.getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue()] + " " + dia.getDayOfMonth();
	}

}
