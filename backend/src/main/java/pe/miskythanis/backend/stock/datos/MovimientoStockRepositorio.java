package pe.miskythanis.backend.stock.datos;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoStockRepositorio extends JpaRepository<MovimientoStock, Long> {

	Page<MovimientoStock> findByVarianteIdOrderByCreadoEnDescIdDesc(Long varianteId, Pageable pagina);

}
