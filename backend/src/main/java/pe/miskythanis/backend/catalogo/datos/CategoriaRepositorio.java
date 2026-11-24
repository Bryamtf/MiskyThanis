package pe.miskythanis.backend.catalogo.datos;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoriaRepositorio extends JpaRepository<Categoria, Long> {

	List<Categoria> findAllByOrderByOrdenAscNombreAsc();

	List<Categoria> findByActivoTrueOrderByOrdenAscNombreAsc();

	boolean existsBySlug(String slug);

	boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

	boolean existsByNombreIgnoreCase(String nombre);

}
