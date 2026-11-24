package pe.miskythanis.backend.catalogo.datos;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface VarianteRepositorio extends JpaRepository<Variante, Long> {

	boolean existsBySku(String sku);

	boolean existsBySkuAndIdNot(String sku, Long id);

	/** Variantes con su producto, categoría, sabor y presentación cargados (para otros módulos). */
	@EntityGraph(attributePaths = { "producto", "producto.categoria", "sabor", "presentacion" })
	List<Variante> findByIdIn(Collection<Long> ids);

	/** Sabores que aparecen en al menos una variante vendible (para los filtros de la tienda). */
	@Query("""
			select distinct s from Variante v join v.sabor s join v.producto p join p.categoria c
			where v.activo = true and s.activo = true and p.activo = true and c.activo = true
			  and (v.presentacion is null or v.presentacion.activo = true)
			order by s.nombre""")
	List<Sabor> saboresEnVenta();

	@Query("""
			select distinct pr from Variante v join v.presentacion pr join v.producto p join p.categoria c
			where v.activo = true and pr.activo = true and p.activo = true and c.activo = true
			  and (v.sabor is null or v.sabor.activo = true)
			order by pr.orden, pr.nombre""")
	List<Presentacion> presentacionesEnVenta();

}
