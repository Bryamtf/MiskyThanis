package pe.miskythanis.backend.configuracion;

import java.math.BigDecimal;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Todos los ajustes editables de la tienda (GET y PUT de /admin/configuracion). */
public record AjustesTienda(
		@NotNull(message = "El WhatsApp de la tienda es obligatorio")
		@Pattern(regexp = "^\\+519\\d{8}$", message = "Debe ser un celular peruano con formato +519XXXXXXXX")
		String whatsappTienda,

		@NotNull(message = "El modo de la tienda es obligatorio")
		ModoTienda modoTienda,

		@NotNull(message = "El horario es obligatorio")
		@Valid
		Horario horario,

		@NotNull(message = "El pedido mínimo es obligatorio")
		@DecimalMin(value = "0.00", message = "El pedido mínimo no puede ser negativo")
		@Digits(integer = 6, fraction = 2, message = "El pedido mínimo admite hasta 2 decimales")
		BigDecimal pedidoMinimo,

		@NotNull(message = "Las horas de expiración son obligatorias")
		@Min(value = 1, message = "Debe ser al menos 1 hora")
		@Max(value = 168, message = "Debe ser como máximo 168 horas (7 días)")
		Integer horasExpiracionPendiente) {
}
