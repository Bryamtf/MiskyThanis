package pe.miskythanis.backend.usuarios;

import java.util.Locale;

final class Emails {

	private Emails() {
	}

	/** Forma canónica del correo: sin espacios alrededor y en minúsculas. */
	static String normalizar(String email) {
		return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
	}

}
