package pe.miskythanis.backend.catalogo.datos;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SaborRepositorio extends JpaRepository<Sabor, Long> {

	List<Sabor> findAllByOrderByNombreAsc();

	boolean existsBySlug(String slug);

	boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

	boolean existsByNombreIgnoreCase(String nombre);

}
