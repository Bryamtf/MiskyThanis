package pe.miskythanis.backend.notificaciones.envio;

import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import pe.miskythanis.backend.notificaciones.PlantillaCorreo;

/**
 * Arma el asunto, el HTML y el texto plano de cada correo con la identidad visual de
 * la marca. Los estilos van en línea porque muchos clientes de correo ignoran {@code <style>}.
 */
@Component
public class PlantillasCorreo {

	private static final String VERDE_900 = "#1B3D24";
	private static final String VERDE_700 = "#2F6B3A";
	private static final String CREMA = "#FAF7F0";
	private static final String BORDE = "#E7E2D6";
	private static final String TEXTO = "#26261F";
	private static final String TEXTO_SUAVE = "#6B6B60";
	private static final String DURAZNO = "#B7795A";

	public CorreoRenderizado renderizar(PlantillaCorreo plantilla, Map<String, Object> datos) {
		return switch (plantilla) {
			case VERIFICACION_EMAIL -> verificacion(datos);
			case RESET_PASSWORD -> restablecer(datos);
			case PEDIDO_RECIBIDO -> pedidoRecibido(datos);
			case PEDIDO_NUEVO_ADMIN -> pedidoNuevoAdmin(datos);
		};
	}

	private CorreoRenderizado verificacion(Map<String, Object> datos) {
		var nombre = texto(datos, "nombre");
		var enlace = texto(datos, "enlace");
		var horas = texto(datos, "horasValidez");
		var asunto = "Confirma tu correo en Misky Thani's";
		var parrafo = "Gracias por crear tu cuenta. Confirma tu correo para tener tu cuenta lista. "
				+ "El enlace vence en " + horas + " horas.";
		return new CorreoRenderizado(asunto,
				html("¡Hola, " + nombre + "!", parrafo, "Confirmar mi correo", enlace,
						"Si no creaste una cuenta, ignora este correo."),
				"""
						¡Hola, %s!

						%s

						Confirma tu correo aquí:
						%s

						Si no creaste una cuenta, ignora este correo.

						Misky Thani's — Unidos en familia, unidos en cada cucharada""".formatted(nombre, parrafo, enlace));
	}

	private CorreoRenderizado restablecer(Map<String, Object> datos) {
		var nombre = texto(datos, "nombre");
		var enlace = texto(datos, "enlace");
		var minutos = texto(datos, "minutosValidez");
		var asunto = "Restablece tu contraseña de Misky Thani's";
		var parrafo = "Recibimos una solicitud para cambiar tu contraseña. El enlace sirve una sola vez y vence en "
				+ minutos + " minutos.";
		return new CorreoRenderizado(asunto,
				html("Hola, " + nombre, parrafo, "Crear nueva contraseña", enlace,
						"Si no lo pediste, ignora este correo: tu contraseña sigue igual."),
				"""
						Hola, %s

						%s

						Crea tu nueva contraseña aquí:
						%s

						Si no lo pediste, ignora este correo: tu contraseña sigue igual.

						Misky Thani's — Unidos en familia, unidos en cada cucharada""".formatted(nombre, parrafo, enlace));
	}

	private CorreoRenderizado pedidoRecibido(Map<String, Object> datos) {
		var nombre = texto(datos, "nombre");
		var codigo = texto(datos, "codigo");
		var detalle = texto(datos, "detalle");
		var total = texto(datos, "total");
		var distrito = texto(datos, "distrito");
		var enlace = texto(datos, "enlace");
		var asunto = "Recibimos tu pedido " + codigo + " — Misky Thani's";
		var parrafo = "Recibimos tu pedido " + codigo + ". Te escribiremos por WhatsApp para confirmarlo y "
				+ "coordinar el delivery a " + distrito + ".";

		var filas = new StringBuilder();
		for (var linea : detalle.split("\n")) {
			filas.append("<tr><td style=\"padding:4px 0;font-family:Arial,Helvetica,sans-serif;font-size:14px;color:")
					.append(TEXTO).append(";\">").append(HtmlUtils.htmlEscape(linea)).append("</td></tr>");
		}
		var bloque = """
				<tr><td style="padding:0 28px 20px;">
				<table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="border-top:1px solid %s;border-bottom:1px solid %s;padding:8px 0;">%s
				<tr><td style="padding:8px 0 4px;font-family:Arial,Helvetica,sans-serif;font-size:15px;font-weight:bold;color:%s;">Total: %s</td></tr>
				<tr><td style="padding:0 0 4px;font-family:Arial,Helvetica,sans-serif;font-size:13px;color:%s;">Delivery: a coordinar por WhatsApp</td></tr>
				</table>
				</td></tr>""".formatted(BORDE, BORDE, filas, VERDE_900, HtmlUtils.htmlEscape(total), TEXTO_SUAVE);

		return new CorreoRenderizado(asunto,
				html("¡Gracias, " + nombre + "!", parrafo, bloque, "Ver mi pedido", enlace,
						"Guarda este correo: con el enlace puedes ver en qué estado está tu pedido."),
				"""
						¡Gracias, %s!

						%s

						%s

						Total: %s
						Delivery: a coordinar por WhatsApp

						Sigue tu pedido aquí:
						%s

						Misky Thani's — Unidos en familia, unidos en cada cucharada""".formatted(
						nombre, parrafo, detalle, total, enlace));
	}

	/** Aviso al admin: lo importante para atenderlo sin abrir el panel, y el botón para confirmarlo. */
	private CorreoRenderizado pedidoNuevoAdmin(Map<String, Object> datos) {
		var codigo = texto(datos, "codigo");
		var nombre = texto(datos, "nombre");
		var telefono = texto(datos, "telefono");
		var distrito = texto(datos, "distrito");
		var direccion = texto(datos, "direccion");
		var detalle = texto(datos, "detalle");
		var total = texto(datos, "total");
		var nota = texto(datos, "nota");
		var enlace = texto(datos, "enlace");

		var asunto = "Nuevo pedido " + codigo + " · " + total + " · " + nombre;
		var parrafo = nombre + " (" + telefono + ") hizo un pedido para " + distrito
				+ ". Llegará también por WhatsApp; confírmalo en el panel.";

		var filas = new StringBuilder();
		for (var linea : detalle.split("\n")) {
			filas.append(fila(linea, TEXTO, false));
		}
		filas.append(fila("Total: " + total, VERDE_900, true));
		if (!direccion.isBlank()) {
			filas.append(fila("Dirección: " + direccion, TEXTO_SUAVE, false));
		}
		if (!nota.isBlank()) {
			filas.append(fila("Nota: " + nota, TEXTO_SUAVE, false));
		}
		var bloque = """
				<tr><td style="padding:0 28px 20px;">
				<table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="border-top:1px solid %s;border-bottom:1px solid %s;padding:8px 0;">%s</table>
				</td></tr>""".formatted(BORDE, BORDE, filas);

		return new CorreoRenderizado(asunto,
				html("Nuevo pedido " + codigo, parrafo, bloque, "Ver el pedido en el panel", enlace,
						"Si sigue pendiente, se cancela solo según la configuración de la tienda."),
				"""
						Nuevo pedido %s

						%s

						%s

						Total: %s
						Dirección: %s
						Nota: %s

						Ver el pedido en el panel:
						%s""".formatted(codigo, parrafo, detalle, total, direccion.isBlank() ? "—" : direccion,
						nota.isBlank() ? "—" : nota, enlace));
	}

	private static String fila(String texto, String color, boolean negrita) {
		return "<tr><td style=\"padding:4px 0;font-family:Arial,Helvetica,sans-serif;font-size:14px;color:" + color
				+ ";" + (negrita ? "font-weight:bold;" : "") + "\">" + HtmlUtils.htmlEscape(texto) + "</td></tr>";
	}

	private static String html(String titulo, String parrafo, String textoBoton, String enlace, String nota) {
		return html(titulo, parrafo, "", textoBoton, enlace, nota);
	}

	/** @param bloqueHtml HTML ya escapado que va debajo del párrafo (puede ser vacío) */
	private static String html(String titulo, String parrafo, String bloqueHtml, String textoBoton, String enlace,
			String nota) {
		var e = (java.util.function.Function<String, String>) HtmlUtils::htmlEscape;
		return """
				<!doctype html>
				<html lang="es"><body style="margin:0;padding:0;background:%s;">
				<table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="background:%s;padding:24px 12px;">
				<tr><td align="center">
				<table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="max-width:480px;background:#ffffff;border:1px solid %s;border-radius:16px;">
				<tr><td style="padding:28px 28px 8px;font-family:Georgia,'Times New Roman',serif;font-size:22px;font-weight:bold;color:%s;">Misky Thani's</td></tr>
				<tr><td style="padding:8px 28px;font-family:Arial,Helvetica,sans-serif;font-size:18px;font-weight:bold;color:%s;">%s</td></tr>
				<tr><td style="padding:8px 28px 20px;font-family:Arial,Helvetica,sans-serif;font-size:15px;line-height:1.5;color:%s;">%s</td></tr>
				%s
				<tr><td align="center" style="padding:0 28px 24px;">
				<a href="%s" style="display:inline-block;background:%s;color:#ffffff;text-decoration:none;font-family:Arial,Helvetica,sans-serif;font-size:15px;font-weight:bold;padding:12px 24px;border-radius:999px;">%s</a>
				</td></tr>
				<tr><td style="padding:0 28px 12px;font-family:Arial,Helvetica,sans-serif;font-size:12px;line-height:1.5;color:%s;">Si el botón no funciona, copia este enlace en tu navegador:<br><span style="word-break:break-all;">%s</span></td></tr>
				<tr><td style="padding:0 28px 24px;font-family:Arial,Helvetica,sans-serif;font-size:12px;color:%s;">%s</td></tr>
				<tr><td style="padding:16px 28px;border-top:1px solid %s;font-family:Georgia,serif;font-style:italic;font-size:13px;color:%s;">Unidos en familia, unidos en cada cucharada</td></tr>
				</table>
				</td></tr></table>
				</body></html>""".formatted(
				CREMA, CREMA, BORDE, VERDE_900, VERDE_900, e.apply(titulo), TEXTO, e.apply(parrafo), bloqueHtml,
				e.apply(enlace), VERDE_700, e.apply(textoBoton), TEXTO_SUAVE, e.apply(enlace),
				TEXTO_SUAVE, e.apply(nota), BORDE, DURAZNO);
	}

	private static String texto(Map<String, Object> datos, String clave) {
		var valor = datos.get(clave);
		if (valor == null) {
			throw new IllegalArgumentException("Falta el dato '" + clave + "' para la plantilla");
		}
		return valor.toString();
	}

}
