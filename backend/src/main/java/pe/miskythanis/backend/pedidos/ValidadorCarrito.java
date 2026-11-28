package pe.miskythanis.backend.pedidos;

import static pe.miskythanis.backend.pedidos.VistasPedidos.MAX_PRODUCTOS;
import static pe.miskythanis.backend.pedidos.VistasPedidos.MAX_UNIDADES_POR_VARIANTE;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import pe.miskythanis.backend.catalogo.CatalogoConsultas;
import pe.miskythanis.backend.catalogo.Disponibilidad;
import pe.miskythanis.backend.comun.error.ErrorNegocio;
import pe.miskythanis.backend.configuracion.ConfiguracionTienda;
import pe.miskythanis.backend.pedidos.VistasPedidos.CarritoValidado;
import pe.miskythanis.backend.pedidos.VistasPedidos.ItemSolicitud;
import pe.miskythanis.backend.pedidos.VistasPedidos.ItemValidado;
import pe.miskythanis.backend.pedidos.VistasPedidos.ProblemaItem;
import pe.miskythanis.backend.stock.Inventario;

/**
 * Recalcula el carrito con los precios y el stock de este momento. Lo usan
 * {@code POST /carrito/validar} y la creación del pedido: el precio que manda el
 * navegador nunca se usa.
 */
@Component
class ValidadorCarrito {

	private final CatalogoConsultas catalogo;
	private final Inventario inventario;
	private final ConfiguracionTienda configuracion;

	ValidadorCarrito(CatalogoConsultas catalogo, Inventario inventario, ConfiguracionTienda configuracion) {
		this.catalogo = catalogo;
		this.inventario = inventario;
		this.configuracion = configuracion;
	}

	@Transactional(readOnly = true)
	CarritoValidado validar(List<ItemSolicitud> items) {
		var cantidades = agrupar(items);
		if (cantidades.size() > MAX_PRODUCTOS) {
			throw new ErrorNegocio(HttpStatus.BAD_REQUEST, CodigosPedidos.DEMASIADOS_PRODUCTOS,
					"Un pedido puede tener hasta " + MAX_PRODUCTOS + " productos distintos.");
		}
		var info = catalogo.variantes(cantidades.keySet());
		var stock = inventario.stockActual(cantidades.keySet());

		var validados = new ArrayList<ItemValidado>();
		var subtotal = BigDecimal.ZERO;
		var sinProblemas = true;
		for (var entrada : cantidades.entrySet()) {
			var id = entrada.getKey();
			var cantidad = entrada.getValue();
			var variante = info.get(id);
			var problemas = new ArrayList<ProblemaItem>();

			if (variante == null || !variante.vendible()) {
				problemas.add(ProblemaItem.NO_DISPONIBLE);
			} else if (stock.getOrDefault(id, 0) < cantidad) {
				problemas.add(ProblemaItem.STOCK_INSUFICIENTE);
			}
			if (cantidad > MAX_UNIDADES_POR_VARIANTE) {
				problemas.add(ProblemaItem.CANTIDAD_MAXIMA);
			}
			sinProblemas &= problemas.isEmpty();

			if (variante == null) {
				validados.add(new ItemValidado(id, null, null, null, null, null, null, cantidad, null,
						Disponibilidad.AGOTADO, problemas));
				continue;
			}
			var subtotalLinea = variante.precio().multiply(BigDecimal.valueOf(cantidad));
			if (variante.vendible()) {
				subtotal = subtotal.add(subtotalLinea);
			}
			validados.add(new ItemValidado(id, variante.productoId(), variante.productoNombre(), variante.productoSlug(),
					variante.descripcion(), variante.miniatura(), variante.precio(), cantidad, subtotalLinea,
					variante.vendible() ? variante.disponibilidad() : Disponibilidad.AGOTADO, problemas));
		}

		var estado = configuracion.estadoActual();
		var minimo = configuracion.ajustes().pedidoMinimo();
		var cumpleMinimo = subtotal.compareTo(minimo) >= 0;
		var total = subtotal; // el delivery se coordina por WhatsApp
		return new CarritoValidado(validados, subtotal, total, minimo, cumpleMinimo, estado.abierta(),
				estado.proximaApertura(), MAX_UNIDADES_POR_VARIANTE, sinProblemas && cumpleMinimo && estado.abierta());
	}

	/**
	 * Lanza el error de la primera línea con problemas, con el carrito completo en
	 * {@code carrito} para que el frontend marque cada línea.
	 */
	void exigirSinProblemas(CarritoValidado carrito) {
		for (var item : carrito.items()) {
			if (item.problemas().isEmpty()) {
				continue;
			}
			var problema = item.problemas().getFirst();
			var error = switch (problema) {
				case NO_DISPONIBLE -> new ErrorNegocio(HttpStatus.CONFLICT, CodigosPedidos.PRODUCTO_NO_DISPONIBLE,
						"Algunos productos de tu carrito ya no están disponibles.");
				case STOCK_INSUFICIENTE -> new ErrorNegocio(HttpStatus.CONFLICT, CodigosPedidos.STOCK_INSUFICIENTE,
						"No tenemos stock suficiente para algunos productos de tu carrito.");
				case CANTIDAD_MAXIMA -> new ErrorNegocio(HttpStatus.BAD_REQUEST, CodigosPedidos.CANTIDAD_MAXIMA,
						"Puedes pedir hasta " + MAX_UNIDADES_POR_VARIANTE + " unidades de cada producto.");
			};
			throw error.con("carrito", carrito);
		}
	}

	/** Suma las líneas repetidas de la misma variante, en el orden en que llegaron. */
	static Map<Long, Integer> agrupar(List<ItemSolicitud> items) {
		var cantidades = new LinkedHashMap<Long, Integer>();
		items.forEach(i -> cantidades.merge(i.varianteId(), i.cantidad(), Integer::sum));
		return cantidades;
	}

}
