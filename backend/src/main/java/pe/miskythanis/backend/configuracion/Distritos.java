package pe.miskythanis.backend.configuracion;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pe.miskythanis.backend.comun.error.ErrorNegocio;
import pe.miskythanis.backend.comun.error.RecursoNoEncontrado;
import pe.miskythanis.backend.configuracion.datos.Distrito;
import pe.miskythanis.backend.configuracion.datos.DistritoRepositorio;

/**
 * Distritos donde se entrega (lista cerrada). API pública: clientes y pedidos la usan
 * para validar el distrito elegido y mostrar su nombre.
 */
@Service
@Transactional(readOnly = true)
public class Distritos {

	public static final String DISTRITO_INVALIDO = "DISTRITO_INVALIDO";
	public static final String NOMBRE_DUPLICADO = "NOMBRE_DUPLICADO";

	private final DistritoRepositorio repositorio;

	Distritos(DistritoRepositorio repositorio) {
		this.repositorio = repositorio;
	}

	public record DistritoVista(Long id, String nombre, boolean activo) {
	}

	public record DistritoSolicitud(
			@NotBlank(message = "Escribe el nombre del distrito")
			@Size(max = 80, message = "El nombre admite hasta 80 caracteres")
			String nombre) {
	}

	public record ActivoSolicitud(@NotNull(message = "Indica si queda activo o no") Boolean activo) {
	}

	/** Los que el cliente puede elegir en el checkout. */
	public List<DistritoVista> activos() {
		return repositorio.findByActivoTrueOrderByNombreAsc().stream().map(Distritos::vista).toList();
	}

	/** Todos, también los inactivos (admin). */
	public List<DistritoVista> todos() {
		return repositorio.findAllByOrderByNombreAsc().stream().map(Distritos::vista).toList();
	}

	/**
	 * Distrito activo para un pedido o una dirección.
	 *
	 * @throws ErrorNegocio {@code DISTRITO_INVALIDO} si no existe o está inactivo
	 */
	public DistritoVista exigirActivo(Long id) {
		return (id == null ? java.util.Optional.<Distrito>empty() : repositorio.findById(id))
				.filter(Distrito::isActivo)
				.map(Distritos::vista)
				.orElseThrow(() -> new ErrorNegocio(HttpStatus.BAD_REQUEST, DISTRITO_INVALIDO,
						"Por ahora no llegamos a ese distrito. Elige uno de la lista."));
	}

	/** Nombre de cada distrito (también de los inactivos, para mostrar pedidos antiguos). */
	public Map<Long, String> nombres(Collection<Long> ids) {
		if (ids.isEmpty()) {
			return Map.of();
		}
		return repositorio.findAllById(ids).stream()
				.collect(Collectors.toMap(Distrito::getId, Distrito::getNombre));
	}

	public String nombre(Long id) {
		return id == null ? null : nombres(List.of(id)).get(id);
	}

	@Transactional
	public DistritoVista crear(DistritoSolicitud solicitud) {
		var nombre = solicitud.nombre().trim();
		if (repositorio.existsByNombreIgnoreCase(nombre)) {
			throw nombreDuplicado();
		}
		return vista(repositorio.save(new Distrito(nombre)));
	}

	@Transactional
	public DistritoVista renombrar(Long id, DistritoSolicitud solicitud) {
		var distrito = buscar(id);
		var nombre = solicitud.nombre().trim();
		if (repositorio.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
			throw nombreDuplicado();
		}
		distrito.renombrar(nombre);
		return vista(distrito);
	}

	@Transactional
	public DistritoVista cambiarActivo(Long id, boolean activo) {
		var distrito = buscar(id);
		distrito.cambiarActivo(activo);
		return vista(distrito);
	}

	private Distrito buscar(Long id) {
		return repositorio.findById(id).orElseThrow(() -> new RecursoNoEncontrado("El distrito no existe."));
	}

	private static ErrorNegocio nombreDuplicado() {
		return new ErrorNegocio(HttpStatus.CONFLICT, NOMBRE_DUPLICADO, "Ya existe un distrito con ese nombre.");
	}

	private static DistritoVista vista(Distrito d) {
		return new DistritoVista(d.getId(), d.getNombre(), d.isActivo());
	}

}
