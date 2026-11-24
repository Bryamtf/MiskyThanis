package pe.miskythanis.backend.usuarios;

/**
 * Datos para crear una cuenta de cliente. Lo usan {@code POST /auth/registro} y, más
 * adelante, el checkout con la casilla "Crear mi cuenta".
 *
 * @param telefono celular en formato {@code +519XXXXXXXX}
 */
public record NuevaCuenta(String nombre, String email, String password, String telefono) {
}
