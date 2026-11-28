package pe.miskythanis.backend.catalogo;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import pe.miskythanis.backend.comun.web.Nulable;

/** Peticiones y respuestas del panel de admin para el catálogo. */
public final class VistasAdmin {

	private VistasAdmin() {
	}

	// --- Listas maestras --------------------------------------------------------

	public record CategoriaAdmin(Long id, String nombre, String slug, int orden, boolean activo) {
	}

	public record SaborAdmin(Long id, String nombre, String slug, boolean activo) {
	}

	public record PresentacionAdmin(Long id, String nombre, int orden, boolean activo) {
	}

	public record CategoriaSolicitud(
			@NotBlank(message = "Escribe el nombre") @Size(max = 80, message = "Máximo 80 caracteres") String nombre,
			@Min(value = 0, message = "El orden no puede ser negativo") Integer orden) {
	}

	public record SaborSolicitud(
			@NotBlank(message = "Escribe el nombre") @Size(max = 80, message = "Máximo 80 caracteres") String nombre) {
	}

	public record PresentacionSolicitud(
			@NotBlank(message = "Escribe el nombre") @Size(max = 80, message = "Máximo 80 caracteres") String nombre,
			@Min(value = 0, message = "El orden no puede ser negativo") Integer orden) {
	}

	public record ActivoSolicitud(@NotNull(message = "Indica si queda activo o no") Boolean activo) {
	}

	// --- Productos ---------------------------------------------------------------

	/**
	 * @param slug opcional: si viene vacío se genera del nombre al crear, y se mantiene
	 *             el actual al editar (para no romper enlaces ya compartidos)
	 */
	public record ProductoSolicitud(
			@NotNull(message = "Elige una categoría") Long categoriaId,

			@NotBlank(message = "Escribe el nombre")
			@Size(max = 120, message = "Máximo 120 caracteres")
			String nombre,

			@Size(max = 140, message = "Máximo 140 caracteres")
			@Pattern(regexp = "^$|^[a-z0-9]+(-[a-z0-9]+)*$",
					message = "Solo minúsculas, números y guiones, por ejemplo yogurt-griego")
			String slug,

			@Size(max = 2000, message = "Máximo 2000 caracteres") String descripcion,

			boolean destacado) {
	}

	public record ProductoResumenAdmin(
			Long id,
			String nombre,
			String slug,
			String categoria,
			boolean activo,
			boolean destacado,
			@Nulable String miniatura,
			int variantes,
			int stockTotal,
			boolean conStockBajo) {
	}

	public record ImagenAdmin(Long id, String url, String miniatura, int orden) {
	}

	public record ProductoAdmin(
			Long id,
			String nombre,
			String slug,
			@Nulable String descripcion,
			CategoriaAdmin categoria,
			boolean destacado,
			boolean activo,
			OffsetDateTime creadoEn,
			List<ImagenAdmin> imagenes,
			List<VarianteAdmin> variantes) {
	}

	/** @param vendible si hoy aparece en la tienda (todo activo: variante, producto, categoría, sabor, presentación) */
	public record VarianteAdmin(
			Long id,
			@Nulable SaborAdmin sabor,
			@Nulable PresentacionAdmin presentacion,
			String descripcion,
			String sku,
			BigDecimal precio,
			int stock,
			int stockMinimo,
			boolean activo,
			boolean vendible,
			Disponibilidad disponibilidad) {
	}

	/** El stock no va aquí: nace en 0 y solo cambia con movimientos de stock. */
	public record VarianteSolicitud(
			Long saborId,
			Long presentacionId,

			@Size(max = 60, message = "Máximo 60 caracteres")
			@Pattern(regexp = "^$|^[A-Z0-9]+(-[A-Z0-9]+)*$",
					message = "Solo mayúsculas, números y guiones, por ejemplo YG-GRIEGO-FRESA-1L")
			String sku,

			@NotNull(message = "Escribe el precio")
			@DecimalMin(value = "0.10", message = "El precio debe ser mayor a 0")
			@Digits(integer = 8, fraction = 2, message = "Hasta 2 decimales")
			BigDecimal precio,

			@NotNull(message = "Escribe el stock mínimo (0 si no quieres alerta)")
			@Min(value = 0, message = "No puede ser negativo")
			@Max(value = 100_000, message = "Demasiado alto")
			Integer stockMinimo) {
	}

	public record OrdenImagenesSolicitud(
			@NotEmpty(message = "Envía los ids de las imágenes en el orden deseado") List<@NotNull Long> ids) {
	}

}
