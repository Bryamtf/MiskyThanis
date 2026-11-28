package pe.miskythanis.backend.stock.datos;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface VarianteStockRepositorio extends JpaRepository<VarianteStock, Long> {

	/**
	 * Bloquea las filas hasta que termine la transacción ({@code SELECT … FOR UPDATE}).
	 * Siempre en orden de id para que dos transacciones no se bloqueen mutuamente.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select v from VarianteStock v where v.id in :ids order by v.id")
	List<VarianteStock> bloquear(Collection<Long> ids);

	List<VarianteStock> findByIdIn(Collection<Long> ids);

	/** Todas las variantes activas (la pantalla de stock del panel). */
	List<VarianteStock> findByActivoTrue();

	/** Variantes activas con stock en el mínimo o por debajo (incluye las agotadas). */
	@Query("select v from VarianteStock v where v.activo = true and v.stock <= v.stockMinimo order by v.stock, v.id")
	List<VarianteStock> conStockBajo();

}
