package pe.miskythanis.backend.clientes;

import java.time.Clock;
import java.time.OffsetDateTime;

import org.springframework.context.event.EventListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import pe.miskythanis.backend.clientes.datos.Cliente;
import pe.miskythanis.backend.clientes.datos.ClienteRepositorio;
import pe.miskythanis.backend.comun.error.ErrorNegocio;
import pe.miskythanis.backend.usuarios.NombreCambiado;
import pe.miskythanis.backend.usuarios.UsuarioRegistrado;

/**
 * Crea o enlaza el cliente cuando se registra una cuenta. Escucha dentro de la misma
 * transacción del registro: si lanza {@code TELEFONO_YA_REGISTRADO}, la cuenta tampoco
 * se crea.
 */
@Component
class EnlaceDeCuentas {

	private final ClienteRepositorio repositorio;
	private final Clock reloj;

	EnlaceDeCuentas(ClienteRepositorio repositorio, Clock reloj) {
		this.repositorio = repositorio;
		this.reloj = reloj;
	}

	@EventListener
	void alRegistrarse(UsuarioRegistrado evento) {
		var ahora = OffsetDateTime.now(reloj);
		var existente = repositorio.findByTelefono(evento.telefono());
		if (existente.isEmpty()) {
			// Celular nuevo: el cliente nace enlazado a la cuenta.
			try {
				repositorio.saveAndFlush(new Cliente(evento.telefono(), evento.nombre(), evento.usuarioId(), ahora));
			} catch (DataIntegrityViolationException e) {
				throw telefonoYaRegistrado(); // otro registro simultáneo con el mismo celular
			}
			return;
		}
		var cliente = existente.get();
		if (cliente.getUsuarioId() != null || cliente.getUsuarioPendienteId() != null) {
			throw telefonoYaRegistrado();
		}
		// Ya existe un invitado con ese celular: el historial se une cuando el admin confirme
		// el primer pedido hecho con esta sesión.
		cliente.marcarUnionPendiente(evento.usuarioId(), ahora);
	}

	/**
	 * El dueño cambió su nombre en "Mis datos": el cliente enlazado lo copia, así el
	 * checkout precarga el nombre nuevo. Un invitado que espera la unión no se toca (sus
	 * datos todavía no son de esta cuenta).
	 */
	@EventListener
	void alCambiarNombre(NombreCambiado evento) {
		repositorio.findByUsuarioId(evento.usuarioId()).ifPresent(cliente -> cliente.actualizarDatos(evento.nombre(),
				cliente.getDistritoId(), cliente.getDireccion(), cliente.getReferencia(), OffsetDateTime.now(reloj)));
	}

	private static ErrorNegocio telefonoYaRegistrado() {
		return new ErrorNegocio(HttpStatus.CONFLICT, CodigosClientes.TELEFONO_YA_REGISTRADO,
				"Ese celular ya pertenece a otra cuenta. Inicia sesión o escríbenos por WhatsApp.");
	}

}
