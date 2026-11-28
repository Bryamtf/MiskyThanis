package pe.miskythanis.backend.clientes.datos;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface ClienteRepositorio extends JpaRepository<Cliente, Long> {

	Optional<Cliente> findByTelefono(String telefono);

	Optional<Cliente> findByUsuarioId(Long usuarioId);

	/** El cliente enlazado a la cuenta o el que espera unirse a ella. */
	@Query("select c from Cliente c where c.usuarioId = :usuarioId or c.usuarioPendienteId = :usuarioId")
	Optional<Cliente> deCuenta(Long usuarioId);

	List<Cliente> findByIdIn(Collection<Long> ids);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Cliente c where c.id = :id")
	Optional<Cliente> bloquear(Long id);

	/**
	 * Crea el cliente invitado si su celular no existe. Si dos pedidos llegan a la vez
	 * con el mismo celular nuevo, el segundo no falla: simplemente no inserta nada.
	 */
	@Modifying
	@Query(value = """
			insert into cliente (telefono, nombre, distrito_id, direccion, referencia, created_at, updated_at)
			values (:telefono, :nombre, :distritoId, :direccion, :referencia, :ahora, :ahora)
			on conflict (telefono) do nothing""", nativeQuery = true)
	int crearSiNoExiste(String telefono, String nombre, Long distritoId, String direccion, String referencia,
			OffsetDateTime ahora);

	/** Búsqueda del admin por celular o nombre; los que compraron hace poco primero. */
	@Query(value = """
			select c from Cliente c
			where :q = ''
			   or c.telefono like concat('%', :q, '%')
			   or lower(c.nombre) like lower(concat('%', :q, '%'))
			order by c.ultimoPedidoEn desc nulls last, c.id desc""",
			countQuery = """
			select count(c) from Cliente c
			where :q = ''
			   or c.telefono like concat('%', :q, '%')
			   or lower(c.nombre) like lower(concat('%', :q, '%'))""")
	Page<Cliente> buscar(String q, Pageable pagina);

}
