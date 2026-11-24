package pe.miskythanis.backend.catalogo.imagenes;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Propiedades de imágenes (prefijo {@code app.imagenes}).
 *
 * @param cloudinaryUrl  {@code cloudinary://<api_key>:<api_secret>@<cloud_name>} (variable CLOUDINARY_URL)
 * @param carpeta        carpeta en Cloudinary; separa desarrollo de producción
 * @param maxPorProducto máximo de imágenes por producto
 */
@ConfigurationProperties("app.imagenes")
public record PropiedadesImagenes(
		String cloudinaryUrl,
		@DefaultValue("misky-thanis/dev") String carpeta,
		@DefaultValue("6") int maxPorProducto) {
}
