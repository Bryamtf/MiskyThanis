package pe.miskythanis.backend.catalogo.imagenes;

import java.io.IOException;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.cloudinary.Cloudinary;
import com.cloudinary.Transformation;
import com.cloudinary.utils.ObjectUtils;

import pe.miskythanis.backend.comun.error.ErrorNegocio;

/**
 * Imágenes en Cloudinary. Si falta {@code CLOUDINARY_URL} la aplicación arranca igual,
 * pero subir imágenes responde 503 (útil en pruebas y en máquinas sin la clave).
 */
@Component
@EnableConfigurationProperties(PropiedadesImagenes.class)
class AlmacenCloudinary implements AlmacenImagenes {

	private static final Logger log = LoggerFactory.getLogger(AlmacenCloudinary.class);

	private final Cloudinary cloudinary;
	private final String carpeta;

	AlmacenCloudinary(PropiedadesImagenes propiedades) {
		this.carpeta = propiedades.carpeta();
		if (StringUtils.hasText(propiedades.cloudinaryUrl())) {
			this.cloudinary = new Cloudinary(propiedades.cloudinaryUrl().trim());
			this.cloudinary.config.secure = true;
		} else {
			this.cloudinary = null;
			log.warn("Falta CLOUDINARY_URL: no se podrán subir imágenes");
		}
	}

	@Override
	public ImagenSubida subir(byte[] contenido) {
		var cliente = exigirCliente();
		try {
			Map<?, ?> resultado = cliente.uploader().upload(contenido, ObjectUtils.asMap(
					"folder", carpeta,
					"resource_type", "image",
					"unique_filename", true,
					"overwrite", false));
			return new ImagenSubida((String) resultado.get("secure_url"), (String) resultado.get("public_id"));
		} catch (IOException | RuntimeException e) {
			log.warn("Cloudinary rechazó o no recibió la imagen: {}", e.getMessage());
			throw new ErrorNegocio(HttpStatus.BAD_GATEWAY, CodigosImagenes.ERROR_SUBIENDO_IMAGEN,
					"No se pudo subir la imagen. Revisa que sea una imagen válida e inténtalo de nuevo.");
		}
	}

	@Override
	public void borrar(String publicId) {
		if (cloudinary == null) {
			log.warn("Falta CLOUDINARY_URL: la imagen {} no se borró de Cloudinary", publicId);
			return;
		}
		try {
			cloudinary.uploader().destroy(publicId, ObjectUtils.asMap("invalidate", true));
		} catch (IOException | RuntimeException e) {
			// La fila ya se borra igual; a lo más queda un archivo huérfano en Cloudinary.
			log.warn("No se pudo borrar la imagen {} de Cloudinary: {}", publicId, e.getMessage());
		}
	}

	@Override
	@SuppressWarnings("rawtypes")
	public String url(String publicId, int anchoMaximo) {
		if (cloudinary == null) {
			return null;
		}
		return cloudinary.url()
				.secure(true)
				.transformation(new Transformation().width(anchoMaximo).crop("limit").fetchFormat("auto").quality("auto"))
				.generate(publicId);
	}

	private Cloudinary exigirCliente() {
		if (cloudinary == null) {
			throw new ErrorNegocio(HttpStatus.SERVICE_UNAVAILABLE, CodigosImagenes.IMAGENES_NO_CONFIGURADAS,
					"La subida de imágenes no está configurada en el servidor.");
		}
		return cloudinary;
	}

}
