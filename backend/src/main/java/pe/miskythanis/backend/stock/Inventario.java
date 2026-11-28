package pe.miskythanis.backend.stock;

import java.text.Normalizer;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import pe.miskythanis.backend.catalogo.CatalogoConsultas;
import pe.miskythanis.backend.comun.error.ErrorNegocio;
import pe.miskythanis.backend.comun.error.RecursoNoEncontrado;
import pe.miskythanis.backend.comun.web.Pagina;
import pe.miskythanis.backend.stock.VistasStock.MovimientoVista;
import pe.miskythanis.backend.stock.VistasStock.StockBajo;
import pe.miskythanis.backend.stock.VistasStock.StockVariante;
import pe.miskythanis.backend.stock.datos.MovimientoStock;
import pe.miskythanis.backend.stock.datos.MovimientoStockRepositorio;
import pe.miskythanis.backend.stock.datos.VarianteStock;
import pe.miskythanis.backend.stock.datos.VarianteStockRepositorio;

/**
 * API pública del módulo de stock. Todo cambio de stock pasa por aquí y deja un
 * movimiento. Las filas se bloquean mientras dura la transacción, así dos pedidos
 * confirmados a la vez no pueden vender la misma última unidad.
 */
@Service
@Transactional
public class Inventario {

	public static final String STOCK_INSUFICIENTE = "STOCK_INSUFICIENTE";
	public static final String CANTIDAD_INVALIDA = "CANTIDAD_INVALIDA";

	private final VarianteStockRepositorio variantes;
	private final MovimientoStockRepositorio movimientos;
	private final CatalogoConsultas catalogo;
	private final Clock reloj;

	Inventario(VarianteStockRepositorio variantes, MovimientoStockRepositorio movimientos,
			CatalogoConsultas catalogo, Clock reloj) {
		this.variantes = variantes;
		this.movimientos = movimientos;
		this.catalogo = catalogo;
		this.reloj = reloj;
	}

	/** Una variante a la que no le alcanza el stock. */
	public record Faltante(Long varianteId, int solicitado, int disponible) {
	}

	// --- Para pedidos ---------------------------------------------------------------

	/**
	 * Comprueba sin bloquear ni descontar (al crear un pedido o validar el carrito).
	 *
	 * @param cantidades varianteId → unidades pedidas
	 * @throws ErrorNegocio {@code STOCK_INSUFICIENTE} con la lista {@code faltantes}
	 */
	@Transactional(readOnly = true)
	public void verificarDisponibilidad(Map<Long, Integer> cantidades) {
		exigirSuficiente(cantidades, variantes.findByIdIn(cantidades.keySet()));
	}

	/** Descuenta al confirmar un pedido ({@code SALIDA_PEDIDO}). Falla si a alguna variante no le alcanza. */
	public void descontarParaPedido(Long pedidoId, Map<Long, Integer> cantidades, Long usuarioId) {
		var bloqueadas = variantes.bloquear(cantidades.keySet());
		exigirSuficiente(cantidades, bloqueadas);
		for (var variante : bloqueadas) {
			registrar(variante, TipoMovimiento.SALIDA_PEDIDO, -cantidades.get(variante.getId()), pedidoId, usuarioId,
					null);
		}
	}

	/** Devuelve al cancelar un pedido ya confirmado ({@code DEVOLUCION}). */
	public void devolverDePedido(Long pedidoId, Map<Long, Integer> cantidades, Long usuarioId) {
		var bloqueadas = variantes.bloquear(cantidades.keySet());
		if (bloqueadas.size() != cantidades.size()) {
			throw new IllegalStateException("Alguna variante del pedido " + pedidoId + " ya no existe");
		}
		for (var variante : bloqueadas) {
			registrar(variante, TipoMovimiento.DEVOLUCION, cantidades.get(variante.getId()), pedidoId, usuarioId,
					null);
		}
	}

	/**
	 * Cancelación de un pedido que ya salió, con el producto perdido. El stock no cambia
	 * (ya se descontó al confirmar), pero queda el registro: una {@code DEVOLUCION} y una
	 * {@code MERMA} por la misma cantidad, para que la pérdida aparezca en el historial.
	 */
	public void registrarPerdidaDePedido(Long pedidoId, Map<Long, Integer> cantidades, Long usuarioId, String nota) {
		var bloqueadas = variantes.bloquear(cantidades.keySet());
		if (bloqueadas.size() != cantidades.size()) {
			throw new IllegalStateException("Alguna variante del pedido " + pedidoId + " ya no existe");
		}
		for (var variante : bloqueadas) {
			var cantidad = cantidades.get(variante.getId());
			registrar(variante, TipoMovimiento.DEVOLUCION, cantidad, pedidoId, usuarioId, nota);
			registrar(variante, TipoMovimiento.MERMA, -cantidad, pedidoId, usuarioId, nota);
		}
	}

	/**
	 * Stock actual de cada variante, sin bloquear. Las que no existen no aparecen.
	 * Uso interno del sistema: al cliente nunca se le muestra la cantidad exacta.
	 */
	@Transactional(readOnly = true)
	public Map<Long, Integer> stockActual(Collection<Long> varianteIds) {
		if (varianteIds.isEmpty()) {
			return Map.of();
		}
		return variantes.findByIdIn(varianteIds).stream()
				.collect(Collectors.toMap(VarianteStock::getId, VarianteStock::getStock));
	}

	// --- Para el admin ------------------------------------------------------------

	/**
	 * ENTRADA y MERMA reciben una cantidad positiva; AJUSTE, positiva o negativa.
	 * El stock nunca queda negativo.
	 */
	public MovimientoVista registrarManual(Long varianteId, TipoMovimiento tipo, int cantidad, String nota,
			Long usuarioId) {
		if (!tipo.esManual()) {
			throw cantidadInvalida("Ese tipo de movimiento lo registra el sistema con los pedidos.");
		}
		var variacion = switch (tipo) {
			case ENTRADA -> {
				if (cantidad <= 0) {
					throw cantidadInvalida("La entrada debe ser mayor a 0.");
				}
				yield cantidad;
			}
			case MERMA -> {
				if (cantidad <= 0) {
					throw cantidadInvalida("Escribe cuántas unidades se perdieron (mayor a 0).");
				}
				yield -cantidad;
			}
			default -> {
				if (cantidad == 0) {
					throw cantidadInvalida("El ajuste no puede ser 0.");
				}
				yield cantidad;
			}
		};

		var bloqueadas = variantes.bloquear(List.of(varianteId));
		if (bloqueadas.isEmpty()) {
			throw new RecursoNoEncontrado("La variante no existe.");
		}
		var variante = bloqueadas.getFirst();
		if (variante.getStock() + variacion < 0) {
			throw new ErrorNegocio(HttpStatus.CONFLICT, STOCK_INSUFICIENTE,
					"Solo hay " + variante.getStock() + " unidades; no se pueden restar " + (-variacion) + ".")
					.con("disponible", variante.getStock());
		}
		return vista(registrar(variante, tipo, variacion, null, usuarioId,
				StringUtils.hasText(nota) ? nota.trim() : null));
	}

	@Transactional(readOnly = true)
	public Pagina<MovimientoVista> movimientos(Long varianteId, Pageable pagina) {
		if (!variantes.existsById(varianteId)) {
			throw new RecursoNoEncontrado("La variante no existe.");
		}
		return Pagina.de(movimientos.findByVarianteIdOrderByCreadoEnDescIdDesc(varianteId, pagina), this::vista);
	}

	/**
	 * Todas las variantes activas con su stock, ordenadas por producto y variante. Con
	 * {@code q} filtra por nombre del producto, variante o SKU (sin tildes ni mayúsculas).
	 */
	@Transactional(readOnly = true)
	public List<StockVariante> listado(String q) {
		var activas = variantes.findByActivoTrue();
		var info = catalogo.variantes(activas.stream().map(VarianteStock::getId).toList());
		var filtro = normalizar(q);
		return activas.stream()
				.filter(v -> info.containsKey(v.getId()))
				.map(v -> {
					var i = info.get(v.getId());
					return new StockVariante(v.getId(), i.productoId(), i.productoNombre(), i.descripcion(), i.sku(),
							i.miniatura(), v.getStock(), v.getStockMinimo(), i.vendible());
				})
				.filter(s -> filtro.isEmpty() || normalizar(s.producto() + " " + s.variante() + " " + s.sku()).contains(filtro))
				.sorted(Comparator.comparing((StockVariante s) -> normalizar(s.producto()))
						.thenComparing(s -> normalizar(s.variante())))
				.toList();
	}

	private static String normalizar(String texto) {
		return texto == null ? ""
				: Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
	}

	@Transactional(readOnly = true)
	public List<StockBajo> stockBajo() {
		var bajas = variantes.conStockBajo();
		var info = catalogo.variantes(bajas.stream().map(VarianteStock::getId).toList());
		return bajas.stream()
				.filter(v -> info.containsKey(v.getId()))
				.map(v -> {
					var i = info.get(v.getId());
					return new StockBajo(v.getId(), i.productoId(), i.productoNombre(), i.descripcion(), i.sku(),
							i.miniatura(), v.getStock(), v.getStockMinimo(), i.vendible());
				})
				.toList();
	}

	// --- Apoyo --------------------------------------------------------------------

	private void exigirSuficiente(Map<Long, Integer> cantidades, List<VarianteStock> encontradas) {
		var porId = encontradas.stream().collect(Collectors.toMap(VarianteStock::getId, Function.identity()));
		var faltantes = new ArrayList<Faltante>();
		cantidades.forEach((id, pedido) -> {
			var variante = porId.get(id);
			var disponible = variante == null ? 0 : variante.getStock();
			if (pedido == null || pedido <= 0) {
				throw cantidadInvalida("Cada producto debe tener al menos 1 unidad.");
			}
			if (disponible < pedido) {
				faltantes.add(new Faltante(id, pedido, disponible));
			}
		});
		if (!faltantes.isEmpty()) {
			throw new ErrorNegocio(HttpStatus.CONFLICT, STOCK_INSUFICIENTE,
					"No hay stock suficiente para algunos productos.")
					.con("faltantes", faltantes);
		}
	}

	private MovimientoStock registrar(VarianteStock variante, TipoMovimiento tipo, int variacion, Long pedidoId,
			Long usuarioId, String nota) {
		var resultante = variante.aplicar(variacion);
		return movimientos.save(new MovimientoStock(variante.getId(), tipo, variacion, resultante, pedidoId,
				usuarioId, nota, OffsetDateTime.now(reloj)));
	}

	private MovimientoVista vista(MovimientoStock m) {
		return new MovimientoVista(m.getId(), m.getVarianteId(), m.getTipo(), m.getCantidad(), m.getStockResultante(),
				m.getPedidoId(), m.getUsuarioId(), m.getNota(), m.getCreadoEn());
	}

	private static ErrorNegocio cantidadInvalida(String detalle) {
		return new ErrorNegocio(HttpStatus.BAD_REQUEST, CANTIDAD_INVALIDA, detalle);
	}

}
