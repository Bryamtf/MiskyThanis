package pe.miskythanis.backend.catalogo;

import java.math.BigDecimal;
import java.util.List;
import pe.miskythanis.backend.comun.web.Nulable;

/** Respuestas de la tienda pública. Nunca incluyen el stock exacto, solo la disponibilidad. */
public final class VistasPublicas {

	private VistasPublicas() {
	}

	public record CategoriaPublica(Long id, String nombre, String slug) {
	}

	public record SaborPublico(Long id, String nombre, String slug) {
	}

	public record PresentacionPublica(Long id, String nombre) {
	}

	/** Opciones para los filtros: solo lo que hoy tiene algo a la venta. */
	public record Filtros(
			List<CategoriaPublica> categorias,
			List<SaborPublico> sabores,
			List<PresentacionPublica> presentaciones) {
	}

	/** @param url hasta 1200 px; @param miniatura hasta 400 px */
	public record Imagen(Long id, String url, String miniatura) {
	}

	/**
	 * Tarjeta de la lista del catálogo.
	 *
	 * @param precioDesde el precio más bajo entre sus variantes
	 * @param precioUnico true si todas las variantes cuestan lo mismo (se muestra sin "Desde")
	 * @param nuevo       creado hace pocos días (etiqueta "Nuevo")
	 * @param varianteUnicaId si el producto tiene una sola variante a la venta, su id: la tienda la agrega
	 *                        directo desde la tarjeta. Con varias, se elige en la página del producto.
	 */
	public record ProductoTarjeta(
			Long id,
			String slug,
			String nombre,
			CategoriaPublica categoria,
			@Nulable Imagen imagen,
			BigDecimal precioDesde,
			boolean precioUnico,
			Disponibilidad disponibilidad,
			boolean destacado,
			boolean nuevo,
			@Nulable Long varianteUnicaId) {
	}

	public record ProductoDetalle(
			Long id,
			String slug,
			String nombre,
			@Nulable String descripcion,
			CategoriaPublica categoria,
			List<Imagen> imagenes,
			List<VariantePublica> variantes,
			BigDecimal precioDesde,
			boolean precioUnico,
			Disponibilidad disponibilidad,
			boolean destacado,
			boolean nuevo) {
	}

	/** @param descripcion por ejemplo "Fresa · 1 L" */
	public record VariantePublica(
			Long id,
			@Nulable SaborPublico sabor,
			@Nulable PresentacionPublica presentacion,
			String descripcion,
			BigDecimal precio,
			Disponibilidad disponibilidad) {
	}

}
