package pe.miskythanis.backend.catalogo.datos;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PresentacionRepositorio extends JpaRepository<Presentacion, Long> {

	List<Presentacion> findAllByOrderByOrdenAscNombreAsc();

	boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

	boolean existsByNombreIgnoreCase(String nombre);

}
