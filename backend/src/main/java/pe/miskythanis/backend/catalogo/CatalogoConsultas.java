package pe.miskythanis.backend.catalogo;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.miskythanis.backend.catalogo.datos.VarianteRepositorio;

/**
 * API pública del catálogo para otros módulos (stock, pedidos). Expone datos de solo
 * lectura; nunca entidades.
 */
@Service
@Transactional(readOnly = true)
public class CatalogoConsultas {

	private final VarianteRepositorio variantes;
	private final ConversorCatalogo conversor;

	CatalogoConsultas(VarianteRepositorio variantes, ConversorCatalogo conversor) {
		this.variantes = variantes;
		this.conversor = conversor;
	}

	/**
	 * Datos de las variantes pedidas. Las que no existen no aparecen en el mapa.
	 *
	 * @param vendible   si hoy se puede comprar (todo activo)
	 * @param descripcion por ejemplo "Fresa · 1 L"
	 * @param miniatura   imagen principal del producto (puede ser null)
	 * @param disponibilidad lo que puede ver el cliente sobre el stock (nunca la cantidad)
	 * @param sabor          nombre del sabor (null si la variante no tiene)
	 */
	public record InfoVariante(
			Long id,
			Long productoId,
			String productoNombre,
			String productoSlug,
			String descripcion,
			String sku,
			BigDecimal precio,
			boolean vendible,
			String miniatura,
			Disponibilidad disponibilidad,
			String sabor) {
	}

	public Map<Long, InfoVariante> variantes(Collection<Long> ids) {
		if (ids.isEmpty()) {
			return Map.of();
		}
		return variantes.findByIdIn(ids).stream()
				.map(v -> new InfoVariante(v.getId(), v.getProducto().getId(), v.getProducto().getNombre(),
						v.getProducto().getSlug(), v.descripcion(), v.getSku(), v.getPrecio(), v.esVendible(),
						v.getProducto().imagenPrincipal().map(conversor::miniatura).orElse(null), v.disponibilidad(),
						v.getSabor() == null ? null : v.getSabor().getNombre()))
				.collect(Collectors.toMap(InfoVariante::id, Function.identity()));
	}

}
