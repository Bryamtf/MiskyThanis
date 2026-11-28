package pe.miskythanis.backend.pedidos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriUtils;

import pe.miskythanis.backend.comun.PropiedadesApp;
import pe.miskythanis.backend.pedidos.datos.Pedido;

/** Enlaces de WhatsApp y de seguimiento, y los textos que llevan. */
@Component
class TextosPedido {

	private final PropiedadesApp app;

	TextosPedido(PropiedadesApp app) {
		this.app = app;
	}

	String seguimientoUrl(Pedido pedido) {
		return app.enlaceFrontend("/seguimiento/" + pedido.getTokenSeguimiento());
	}

	/** El pedido en el panel del admin (para el correo de aviso). */
	String panelUrl(Pedido pedido) {
		return app.enlaceFrontend("/admin/pedidos/" + pedido.getId());
	}

	/** El mensaje que el cliente envía a la tienda al terminar el checkout. */
	String whatsappPedido(Pedido pedido, String distrito, String whatsappTienda) {
		var detalle = pedido.getItems().stream()
				.map(i -> "• " + i.getCantidad() + " × " + i.nombreCompleto() + ": " + soles(i.getSubtotal()))
				.collect(Collectors.joining("\n"));
		var texto = new StringBuilder()
				.append("¡Hola, Misky Thani's! Quiero hacer este pedido:\n\n")
				.append("*Pedido ").append(pedido.getCodigo()).append("*\n")
				.append(detalle).append("\n\n")
				.append("*Total: ").append(soles(pedido.getTotal())).append("*\n")
				.append("Delivery: a coordinar\n\n")
				.append("Nombre: ").append(pedido.getNombreContacto()).append('\n')
				.append("Distrito: ").append(distrito).append('\n');
		if (StringUtils.hasText(pedido.getDireccion())) {
			texto.append("Dirección: ").append(pedido.getDireccion()).append('\n');
		}
		if (StringUtils.hasText(pedido.getReferencia())) {
			texto.append("Referencia: ").append(pedido.getReferencia()).append('\n');
		}
		if (StringUtils.hasText(pedido.getNota())) {
			texto.append("Nota: ").append(pedido.getNota()).append('\n');
		}
		texto.append("\nSigue tu pedido aquí: ").append(seguimientoUrl(pedido));
		return wa(whatsappTienda, texto.toString());
	}

	/** Desde la página de seguimiento, para escribirle a la tienda sobre este pedido. */
	String whatsappConsulta(Pedido pedido, String whatsappTienda) {
		return wa(whatsappTienda, "Hola, Misky Thani's. Les escribo por mi pedido " + pedido.getCodigo() + ".");
	}

	/** Desde el panel, para escribirle al cliente. */
	String whatsappCliente(Pedido pedido) {
		return wa(pedido.getTelefonoContacto(), "Hola, " + primerNombre(pedido.getNombreContacto())
				+ ". Te escribimos de Misky Thani's por tu pedido " + pedido.getCodigo() + ".");
	}

	/** {@code https://wa.me/51987654321?text=...}; null si no hay número. */
	static String wa(String celular, String texto) {
		if (!StringUtils.hasText(celular)) {
			return null;
		}
		return "https://wa.me/" + celular.replace("+", "") + "?text=" + UriUtils.encode(texto, StandardCharsets.UTF_8);
	}

	static String soles(BigDecimal monto) {
		return "S/ " + monto.setScale(2, RoundingMode.HALF_UP).toPlainString();
	}

	/** {@code +51987654321} → {@code +51 9** *** 321}. */
	static String enmascarar(String celular) {
		if (celular == null || celular.length() < 7) {
			return "***";
		}
		return celular.substring(0, 3) + " " + celular.charAt(3) + "** *** " + celular.substring(celular.length() - 3);
	}

	static String primerNombre(String nombre) {
		var limpio = nombre == null ? "" : nombre.trim();
		var espacio = limpio.indexOf(' ');
		return espacio > 0 ? limpio.substring(0, espacio) : limpio;
	}

}
