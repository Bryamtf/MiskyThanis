package pe.miskythanis.backend.catalogo.datos;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProductoRepositorio extends JpaRepository<Producto, Long> {

	/**
	 * Condición de "visible en la tienda": producto y categoría activos, y al menos una
	 * variante activa con sabor y presentación activos (o sin ellos). Los filtros de
	 * sabor y presentación se aplican sobre esa misma variante.
	 * <p>
	 * {@code :patron} ya viene en minúsculas, sin tildes y con % y _ escapados.
	 */
	String VISIBLES = """
			FROM producto p
			JOIN categoria c ON c.id = p.categoria_id
			WHERE p.activo AND c.activo
			  AND (CAST(:categoria AS text) IS NULL OR c.slug = CAST(:categoria AS text))
			  AND (CAST(:destacado AS boolean) IS NULL OR p.destacado = CAST(:destacado AS boolean))
			  AND (CAST(:patron AS text) IS NULL
			       OR unaccent(lower(p.nombre)) LIKE CAST(:patron AS text) ESCAPE '\\'
			       OR unaccent(lower(coalesce(p.descripcion, ''))) LIKE CAST(:patron AS text) ESCAPE '\\')
			  AND EXISTS (
			      SELECT 1 FROM variante v
			      LEFT JOIN sabor s ON s.id = v.sabor_id
			      LEFT JOIN presentacion pr ON pr.id = v.presentacion_id
			      WHERE v.producto_id = p.id AND v.activo
			        AND (s.id IS NULL OR s.activo)
			        AND (pr.id IS NULL OR pr.activo)
			        AND (CAST(:sabor AS text) IS NULL OR s.slug = CAST(:sabor AS text))
			        AND (CAST(:presentacion AS bigint) IS NULL OR pr.id = CAST(:presentacion AS bigint)))
			""";

	/** Ids de productos visibles: destacados primero, luego por nombre. */
	@Query(value = "SELECT p.id " + VISIBLES + " ORDER BY p.destacado DESC, p.nombre ASC, p.id ASC",
			countQuery = "SELECT count(*) " + VISIBLES,
			nativeQuery = true)
	Page<Long> buscarVisibles(String categoria, String sabor, Long presentacion, String patron, Boolean destacado,
			Pageable pagina);

	/** Carga productos con su categoría (las variantes e imágenes se cargan en lote, ver default_batch_fetch_size). */
	@EntityGraph(attributePaths = { "categoria" })
	List<Producto> findByIdIn(Collection<Long> ids);

	@EntityGraph(attributePaths = { "categoria" })
	Optional<Producto> findBySlug(String slug);

	boolean existsBySlug(String slug);

	boolean existsBySlugAndIdNot(String slug, Long id);

	/** Listado del admin, incluye inactivos. */
	@Query(value = """
			select p from Producto p join fetch p.categoria c
			where (:categoriaId is null or c.id = :categoriaId)
			  and (:activo is null or p.activo = :activo)
			  and (:patron is null or lower(p.nombre) like :patron)""",
			countQuery = """
			select count(p) from Producto p join p.categoria c
			where (:categoriaId is null or c.id = :categoriaId)
			  and (:activo is null or p.activo = :activo)
			  and (:patron is null or lower(p.nombre) like :patron)""")
	Page<Producto> buscarAdmin(Long categoriaId, Boolean activo, String patron, Pageable pagina);

}
