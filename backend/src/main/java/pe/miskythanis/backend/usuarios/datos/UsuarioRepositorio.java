package pe.miskythanis.backend.usuarios.datos;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import pe.miskythanis.backend.usuarios.Rol;

public interface UsuarioRepositorio extends JpaRepository<Usuario, Long> {

	/** El correo debe venir ya normalizado (minúsculas, sin espacios). */
	Optional<Usuario> findByEmail(String email);

	/** Correos de los administradores activos (reciben el aviso de cada pedido nuevo). */
	@Query("select u.email from Usuario u where u.rol = pe.miskythanis.backend.usuarios.Rol.ADMIN and u.activo = true")
	java.util.List<String> correosDeAdministradores();

	boolean existsByEmail(String email);

	boolean existsByRol(Rol rol);

}
