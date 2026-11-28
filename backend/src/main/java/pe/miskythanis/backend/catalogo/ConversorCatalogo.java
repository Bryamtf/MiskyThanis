package pe.miskythanis.backend.catalogo;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Component;

import pe.miskythanis.backend.catalogo.VistasAdmin.CategoriaAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.ImagenAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.PresentacionAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.ProductoAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.ProductoResumenAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.SaborAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.VarianteAdmin;
import pe.miskythanis.backend.catalogo.VistasPublicas.CategoriaPublica;
import pe.miskythanis.backend.catalogo.VistasPublicas.Imagen;
import pe.miskythanis.backend.catalogo.VistasPublicas.PresentacionPublica;
import pe.miskythanis.backend.catalogo.VistasPublicas.ProductoDetalle;
import pe.miskythanis.backend.catalogo.VistasPublicas.ProductoTarjeta;
import pe.miskythanis.backend.catalogo.VistasPublicas.SaborPublico;
import pe.miskythanis.backend.catalogo.VistasPublicas.VariantePublica;
import pe.miskythanis.backend.catalogo.datos.Categoria;
import pe.miskythanis.backend.catalogo.datos.Presentacion;
import pe.miskythanis.backend.catalogo.datos.Producto;
import pe.miskythanis.backend.catalogo.datos.ProductoImagen;
import pe.miskythanis.backend.catalogo.datos.Sabor;
import pe.miskythanis.backend.catalogo.datos.Variante;
import pe.miskythanis.backend.catalogo.imagenes.AlmacenImagenes;

/** Convierte entidades del catálogo en las respuestas de la API (manual, sin MapStruct). */
@Component
class ConversorCatalogo {

	/** Un producto lleva la etiqueta "Nuevo" durante estos días desde que se creó. */
	private static final Duration DURACION_NUEVO = Duration.ofDays(14);
	private static final int ANCHO_GRANDE = 1200;
	private static final int ANCHO_MINIATURA = 400;

	private final AlmacenImagenes almacen;
	private final Clock reloj;

	ConversorCatalogo(AlmacenImagenes almacen, Clock reloj) {
		this.almacen = almacen;
		this.reloj = reloj;
	}

	// --- Público ------------------------------------------------------------------

	CategoriaPublica categoriaPublica(Categoria c) {
		return new CategoriaPublica(c.getId(), c.getNombre(), c.getSlug());
	}

	SaborPublico saborPublico(Sabor s) {
		return s == null ? null : new SaborPublico(s.getId(), s.getNombre(), s.getSlug());
	}

	PresentacionPublica presentacionPublica(Presentacion p) {
		return p == null ? null : new PresentacionPublica(p.getId(), p.getNombre());
	}

	/** El producto debe tener al menos una variante vendible. */
	ProductoTarjeta tarjeta(Producto p) {
		var variantes = p.variantesVendibles();
		return new ProductoTarjeta(p.getId(), p.getSlug(), p.getNombre(), categoriaPublica(p.getCategoria()),
				p.imagenPrincipal().map(this::imagen).orElse(null),
				precioDesde(variantes), precioUnico(variantes), disponibilidad(variantes),
				p.isDestacado(), esNuevo(p), variantes.size() == 1 ? variantes.getFirst().getId() : null);
	}

	ProductoDetalle detalle(Producto p) {
		var variantes = p.variantesVendibles().stream()
				.sorted(Comparator
						.comparing((Variante v) -> v.getPresentacion() == null ? -1 : v.getPresentacion().getOrden())
						.thenComparing(v -> v.getSabor() == null ? "" : v.getSabor().getNombre()))
				.toList();
		return new ProductoDetalle(p.getId(), p.getSlug(), p.getNombre(), p.getDescripcion(),
				categoriaPublica(p.getCategoria()),
				p.getImagenes().stream().map(this::imagen).toList(),
				variantes.stream().map(this::variantePublica).toList(),
				precioDesde(variantes), precioUnico(variantes), disponibilidad(variantes),
				p.isDestacado(), esNuevo(p));
	}

	private VariantePublica variantePublica(Variante v) {
		return new VariantePublica(v.getId(), saborPublico(v.getSabor()), presentacionPublica(v.getPresentacion()),
				v.descripcion(), v.getPrecio(), v.disponibilidad());
	}

	Imagen imagen(ProductoImagen i) {
		return new Imagen(i.getId(), url(i, ANCHO_GRANDE), url(i, ANCHO_MINIATURA));
	}

	/** Si Cloudinary no está configurado, se usa la URL original guardada. */
	private String url(ProductoImagen i, int ancho) {
		var optimizada = almacen.url(i.getPublicId(), ancho);
		return optimizada != null ? optimizada : i.getUrl();
	}

	private static BigDecimal precioDesde(List<Variante> variantes) {
		return variantes.stream().map(Variante::getPrecio).min(BigDecimal::compareTo).orElse(null);
	}

	private static boolean precioUnico(List<Variante> variantes) {
		return variantes.stream().map(Variante::getPrecio).map(BigDecimal::stripTrailingZeros).distinct().count() <= 1;
	}

	private static Disponibilidad disponibilidad(List<Variante> variantes) {
		return Disponibilidad.mejor(variantes.stream().map(Variante::disponibilidad).toList());
	}

	private boolean esNuevo(Producto p) {
		return p.getCreadoEn().isAfter(OffsetDateTime.now(reloj).minus(DURACION_NUEVO));
	}

	// --- Admin --------------------------------------------------------------------

	CategoriaAdmin categoriaAdmin(Categoria c) {
		return new CategoriaAdmin(c.getId(), c.getNombre(), c.getSlug(), c.getOrden(), c.isActivo());
	}

	SaborAdmin saborAdmin(Sabor s) {
		return s == null ? null : new SaborAdmin(s.getId(), s.getNombre(), s.getSlug(), s.isActivo());
	}

	PresentacionAdmin presentacionAdmin(Presentacion p) {
		return p == null ? null : new PresentacionAdmin(p.getId(), p.getNombre(), p.getOrden(), p.isActivo());
	}

	ProductoResumenAdmin resumenAdmin(Producto p) {
		var activas = p.getVariantes().stream().filter(Variante::isActivo).toList();
		return new ProductoResumenAdmin(p.getId(), p.getNombre(), p.getSlug(), p.getCategoria().getNombre(),
				p.isActivo(), p.isDestacado(),
				p.imagenPrincipal().map(i -> url(i, ANCHO_MINIATURA)).orElse(null),
				activas.size(),
				activas.stream().mapToInt(Variante::getStock).sum(),
				activas.stream().anyMatch(v -> v.getStock() <= v.getStockMinimo()));
	}

	ProductoAdmin productoAdmin(Producto p) {
		return new ProductoAdmin(p.getId(), p.getNombre(), p.getSlug(), p.getDescripcion(),
				categoriaAdmin(p.getCategoria()), p.isDestacado(), p.isActivo(), p.getCreadoEn(),
				p.getImagenes().stream()
						.map(i -> new ImagenAdmin(i.getId(), url(i, ANCHO_GRANDE), url(i, ANCHO_MINIATURA), i.getOrden()))
						.toList(),
				p.getVariantes().stream().map(this::varianteAdmin).toList());
	}

	VarianteAdmin varianteAdmin(Variante v) {
		return new VarianteAdmin(v.getId(), saborAdmin(v.getSabor()), presentacionAdmin(v.getPresentacion()),
				v.descripcion(), v.getSku(), v.getPrecio(), v.getStock(), v.getStockMinimo(), v.isActivo(),
				v.esVendible(), v.disponibilidad());
	}

	String miniatura(ProductoImagen i) {
		return url(i, ANCHO_MINIATURA);
	}

}
