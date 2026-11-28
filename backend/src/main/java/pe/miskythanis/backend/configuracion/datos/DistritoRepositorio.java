package pe.miskythanis.backend.configuracion.datos;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DistritoRepositorio extends JpaRepository<Distrito, Long> {

	List<Distrito> findAllByOrderByNombreAsc();

	List<Distrito> findByActivoTrueOrderByNombreAsc();

	boolean existsByNombreIgnoreCase(String nombre);

	boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

}
