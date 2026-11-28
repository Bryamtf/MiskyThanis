package pe.miskythanis.backend.comun.web;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.PropertyCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.media.Schema;

/**
 * Hace que el OpenAPI diga la verdad sobre las respuestas, para que los tipos que genera
 * el frontend ({@code npm run api:tipos}) sean exactos:
 * <ul>
 * <li>En las respuestas todos los campos están siempre presentes (Jackson escribe también
 * los null), así que se marcan como obligatorios.</li>
 * <li>Los que pueden valer {@code null} llevan {@link Nulable} y salen como {@code tipo | null}.</li>
 * <li>Las peticiones (records que terminan en {@code Solicitud}) no se tocan: ahí un campo
 * opcional se puede omitir.</li>
 * </ul>
 */
@Configuration
class ConfiguracionOpenApi {

	private static final String SUFIJO_PETICION = "Solicitud";

	/** Marca como nulable cada propiedad anotada con {@link Nulable}. */
	@Bean
	PropertyCustomizer propiedadesNulables() {
		return (schema, tipo) -> {
			var anotaciones = tipo.getCtxAnnotations();
			var nulable = anotaciones != null && Stream.of(anotaciones).anyMatch(Nulable.class::isInstance);
			return nulable ? admitirNull(schema) : schema;
		};
	}

	/** Todas las propiedades de las respuestas son obligatorias (presentes, aunque valgan null). */
	@Bean
	OpenApiCustomizer respuestasCompletas() {
		return openApi -> {
			if (openApi.getComponents() == null || openApi.getComponents().getSchemas() == null) {
				return;
			}
			openApi.getComponents().getSchemas().forEach((nombre, schema) -> {
				if (!nombre.endsWith(SUFIJO_PETICION) && schema.getProperties() != null) {
					schema.setRequired(new ArrayList<>(schema.getProperties().keySet()));
				}
			});
		};
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	private static Schema admitirNull(Schema schema) {
		// Una referencia a otro objeto: OpenAPI 3.1 lo expresa como "uno de: el objeto o null".
		if (schema.get$ref() != null) {
			var referencia = new Schema<>().$ref(schema.get$ref());
			var nulo = new Schema<>().types(Set.of("null"));
			var resultado = new Schema<>();
			resultado.setOneOf(List.of(referencia, nulo));
			resultado.setDescription(schema.getDescription());
			return resultado;
		}
		if (schema.getTypes() != null && !schema.getTypes().isEmpty()) {
			schema.addType("null");
		} else if (schema.getType() != null) {
			schema.addType(schema.getType());
			schema.addType("null");
		}
		return schema;
	}

}
