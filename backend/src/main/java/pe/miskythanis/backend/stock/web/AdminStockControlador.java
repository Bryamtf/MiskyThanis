package pe.miskythanis.backend.stock.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import pe.miskythanis.backend.comun.seguridad.ClaimsJwt;
import pe.miskythanis.backend.comun.web.Pagina;
import pe.miskythanis.backend.comun.web.Paginacion;
import pe.miskythanis.backend.stock.Inventario;
import pe.miskythanis.backend.stock.VistasStock.MovimientoSolicitud;
import pe.miskythanis.backend.stock.VistasStock.MovimientoVista;
import pe.miskythanis.backend.stock.VistasStock.StockBajo;
import pe.miskythanis.backend.stock.VistasStock.StockVariante;

/** Admin: movimientos manuales de stock y alertas de stock bajo. */
@RestController
@RequestMapping("/api/v1/admin")
class AdminStockControlador {

	private final Inventario inventario;

	AdminStockControlador(Inventario inventario) {
		this.inventario = inventario;
	}

	/**
	 * ENTRADA, AJUSTE o MERMA. En el celular, los toques de − / + se acumulan en pantalla y se
	 * guardan como un solo AJUSTE con la diferencia (por ejemplo +5).
	 */
	@PostMapping("/variantes/{id}/stock")
	@ResponseStatus(HttpStatus.CREATED)
	MovimientoVista registrar(@PathVariable Long id, @Valid @RequestBody MovimientoSolicitud solicitud,
			Authentication autenticacion) {
		return inventario.registrarManual(id, solicitud.tipo(), solicitud.cantidad(), solicitud.nota(),
				ClaimsJwt.usuarioIdOpcional(autenticacion));
	}

	@GetMapping("/variantes/{id}/movimientos")
	Pagina<MovimientoVista> movimientos(@PathVariable Long id,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return inventario.movimientos(id, Paginacion.de(page, size));
	}

	/** Todas las variantes activas con su stock (pantalla de stock del panel). */
	@GetMapping("/stock")
	List<StockVariante> listado(@RequestParam(required = false) String q) {
		return inventario.listado(q);
	}

	@GetMapping("/stock/bajo")
	List<StockBajo> stockBajo() {
		return inventario.stockBajo();
	}

}
