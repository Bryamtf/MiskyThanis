package pe.miskythanis.backend.clientes;

/** Códigos de error del módulo de clientes (propiedad {@code codigo} del ProblemDetail). */
public final class CodigosClientes {

	/** Registro: el celular ya pertenece a otra cuenta (o a una que espera unirse a él). */
	public static final String TELEFONO_YA_REGISTRADO = "TELEFONO_YA_REGISTRADO";

	/** Admin: el celular nuevo es de otro cliente y no se pidió unirlos. */
	public static final String TELEFONO_EN_USO = "TELEFONO_EN_USO";

	/** Admin: los dos clientes tienen cuentas distintas; no se pueden unir. */
	public static final String NO_SE_PUEDEN_UNIR = "NO_SE_PUEDEN_UNIR";

	/** La cuenta todavía no tiene un cliente enlazado (no puede guardar su dirección). */
	public static final String CLIENTE_NO_ENLAZADO = "CLIENTE_NO_ENLAZADO";

	private CodigosClientes() {
	}

}
