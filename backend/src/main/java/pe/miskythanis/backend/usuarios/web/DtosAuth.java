package pe.miskythanis.backend.usuarios.web;


import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Cuerpos de petición y respuesta de /auth y /me. */
final class DtosAuth {

	private DtosAuth() {
	}

	// BCrypt solo usa los primeros 72 bytes; 64 caracteres deja margen para tildes y emojis.
	static final int PASSWORD_MIN = 8;
	static final int PASSWORD_MAX = 64;

	record RegistroSolicitud(
			@NotBlank(message = "Escribe tu nombre")
			@Size(max = 100, message = "El nombre admite hasta 100 caracteres")
			String nombre,

			@NotBlank(message = "Escribe tu correo")
			@Email(message = "El correo no es válido")
			@Size(max = 254, message = "El correo es demasiado largo")
			String email,

			@NotBlank(message = "Escribe una contraseña")
			@Size(min = PASSWORD_MIN, max = PASSWORD_MAX, message = "La contraseña debe tener entre 8 y 64 caracteres")
			String password,

			@NotBlank(message = "Escribe tu celular")
			@Pattern(regexp = "^\\+519\\d{8}$", message = "El celular debe tener el formato +519XXXXXXXX")
			String telefono) {
	}

	record LoginSolicitud(
			@NotBlank(message = "Escribe tu correo") String email,
			@NotBlank(message = "Escribe tu contraseña") String password) {
	}

	record EmailSolicitud(
			@NotBlank(message = "Escribe tu correo")
			@Email(message = "El correo no es válido")
			String email) {
	}

	record TokenSolicitud(@NotBlank(message = "Falta el token") String token) {
	}

	record RestablecerSolicitud(
			@NotBlank(message = "Falta el token") String token,

			@NotBlank(message = "Escribe una contraseña")
			@Size(min = PASSWORD_MIN, max = PASSWORD_MAX, message = "La contraseña debe tener entre 8 y 64 caracteres")
			String password) {
	}

	record CambiarNombreSolicitud(
			@NotBlank(message = "Escribe tu nombre")
			@Size(max = 100, message = "El nombre admite hasta 100 caracteres")
			String nombre) {
	}

	record CambiarPasswordSolicitud(
			@NotBlank(message = "Escribe tu contraseña actual") String actual,

			@NotBlank(message = "Escribe la nueva contraseña")
			@Size(min = PASSWORD_MIN, max = PASSWORD_MAX, message = "La contraseña debe tener entre 8 y 64 caracteres")
			String nueva) {
	}


}
