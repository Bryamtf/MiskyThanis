package pe.miskythanis.backend.notificaciones.datos;

import java.time.OffsetDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CorreoPendienteRepositorio extends JpaRepository<CorreoPendiente, Long> {

	/**
	 * Toma el siguiente correo listo para enviar y lo bloquea. {@code SKIP LOCKED} evita
	 * que dos procesos envíen el mismo correo si algún día hay más de una instancia.
	 */
	@Query(value = """
			SELECT * FROM correo_pendiente
			WHERE estado = 'PENDIENTE' AND proximo_intento_at <= :ahora
			ORDER BY id
			LIMIT 1
			FOR UPDATE SKIP LOCKED""", nativeQuery = true)
	Optional<CorreoPendiente> siguienteParaEnviar(OffsetDateTime ahora);

}
