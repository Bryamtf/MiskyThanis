package pe.miskythanis.backend.usuarios.datos;

import java.time.OffsetDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface TokenUsuarioRepositorio extends JpaRepository<TokenUsuario, Long> {

	/** Bloquea la fila para que dos peticiones simultáneas no usen el mismo token. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<TokenUsuario> findByTokenHashAndTipo(String tokenHash, TipoToken tipo);

	/** Revoca todos los tokens vigentes de un tipo (por ejemplo, cerrar todas las sesiones). */
	@Modifying(flushAutomatically = true)
	@Query("""
			update TokenUsuario t set t.usadoEn = :ahora
			where t.usuario.id = :usuarioId and t.tipo = :tipo and t.usadoEn is null""")
	int invalidarVigentes(Long usuarioId, TipoToken tipo, OffsetDateTime ahora);

	@Modifying
	@Query("delete from TokenUsuario t where t.expiraEn < :limite")
	int borrarExpiradosAntesDe(OffsetDateTime limite);

}
