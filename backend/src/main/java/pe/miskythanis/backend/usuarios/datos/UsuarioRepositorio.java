package pe.miskythanis.backend.usuarios.datos;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.miskythanis.backend.usuarios.Rol;

public interface UsuarioRepositorio extends JpaRepository<Usuario, Long> {

	/** El correo debe venir ya normalizado (minúsculas, sin espacios). */
	Optional<Usuario> findByEmail(String email);

	boolean existsByEmail(String email);

	boolean existsByRol(Rol rol);

}
