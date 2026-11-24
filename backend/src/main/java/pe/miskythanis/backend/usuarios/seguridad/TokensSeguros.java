package pe.miskythanis.backend.usuarios.seguridad;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/** Tokens aleatorios para enlaces de correo y cookies, y su hash para guardarlos. */
public final class TokensSeguros {

	private static final SecureRandom ALEATORIO = new SecureRandom();
	private static final int BYTES = 32; // 256 bits

	private TokensSeguros() {
	}

	/** Token de 256 bits en Base64 URL-safe, sin relleno (apto para URLs y cookies). */
	public static String generar() {
		var bytes = new byte[BYTES];
		ALEATORIO.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	/**
	 * SHA-256 en hexadecimal. Basta un hash rápido (no BCrypt) porque el token es
	 * aleatorio y largo: no se puede adivinar por fuerza bruta.
	 */
	public static String hash(String token) {
		try {
			var digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 no disponible", e);
		}
	}

}
