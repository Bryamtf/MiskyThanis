package pe.miskythanis.backend.comun.web;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Este campo de una respuesta puede llegar en {@code null}. En el OpenAPI (y en los tipos
 * TypeScript que el frontend genera de él) sale como {@code tipo | null}; los campos sin
 * esta marca salen como siempre presentes. Ver {@code ConfiguracionOpenApi}.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.RECORD_COMPONENT, ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER })
public @interface Nulable {
}
