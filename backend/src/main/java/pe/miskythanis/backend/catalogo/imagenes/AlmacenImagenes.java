package pe.miskythanis.backend.catalogo.imagenes;

/** Dónde viven las imágenes de los productos. Nunca en el disco del servidor. */
public interface AlmacenImagenes {

	ImagenSubida subir(byte[] contenido);

	/** Borra la imagen del almacén. No falla si ya no existía. */
	void borrar(String publicId);

	/** URL optimizada (formato y calidad automáticos) con un ancho máximo en píxeles. */
	String url(String publicId, int anchoMaximo);

	record ImagenSubida(String url, String publicId) {
	}

}
