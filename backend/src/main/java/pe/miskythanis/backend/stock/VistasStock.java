package pe.miskythanis.backend.stock;

import java.time.OffsetDateTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Peticiones y respuestas de stock (solo admin). */
public final class VistasStock {

	private VistasStock() {
	}

	/**
	 * @param tipo     ENTRADA, AJUSTE o MERMA
	 * @param cantidad ENTRADA y MERMA: positiva (cuánto entra o se pierde).
	 *                 AJUSTE: positiva o negativa (la corrección, por ejemplo -2)
	 */
	public record MovimientoSolicitud(
			@NotNull(message = "Elige el tipo de movimiento") TipoMovimiento tipo,
			@NotNull(message = "Escribe la cantidad") Integer cantidad,
			@Size(max = 300, message = "Máximo 300 caracteres") String nota) {
	}

	public record MovimientoVista(
			Long id,
			Long varianteId,
			TipoMovimiento tipo,
			int cantidad,
			int stockResultante,
			Long pedidoId,
			Long usuarioId,
			String nota,
			OffsetDateTime creadoEn) {
	}

	public record StockBajo(
			Long varianteId,
			Long productoId,
			String producto,
			String variante,
			String sku,
			String miniatura,
			int stock,
			int stockMinimo,
			boolean vendible) {
	}

}
