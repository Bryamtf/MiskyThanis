package pe.miskythanis.backend.usuarios;

/** Códigos de error del módulo de usuarios (propiedad {@code codigo} del ProblemDetail). */
public final class CodigosUsuarios {

	public static final String EMAIL_YA_REGISTRADO = "EMAIL_YA_REGISTRADO";
	public static final String CREDENCIALES_INVALIDAS = "CREDENCIALES_INVALIDAS";
	public static final String CUENTA_BLOQUEADA = "CUENTA_BLOQUEADA";
	public static final String CUENTA_DESACTIVADA = "CUENTA_DESACTIVADA";
	public static final String SESION_INVALIDA = "SESION_INVALIDA";
	public static final String TOKEN_INVALIDO = "TOKEN_INVALIDO";
	public static final String PASSWORD_ACTUAL_INCORRECTA = "PASSWORD_ACTUAL_INCORRECTA";
	public static final String ORIGEN_NO_PERMITIDO = "ORIGEN_NO_PERMITIDO";

	private CodigosUsuarios() {
	}

}
