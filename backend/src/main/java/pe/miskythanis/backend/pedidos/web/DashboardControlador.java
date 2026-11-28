package pe.miskythanis.backend.pedidos.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.miskythanis.backend.pedidos.Dashboard;
import pe.miskythanis.backend.pedidos.Dashboard.DashboardVista;

/** Solo admin (la regla está en SeguridadConfig: /api/v1/admin/**). */
@RestController
class DashboardControlador {

	private final Dashboard dashboard;

	DashboardControlador(Dashboard dashboard) {
		this.dashboard = dashboard;
	}

	@GetMapping("/api/v1/admin/dashboard")
	DashboardVista resumen() {
		return dashboard.resumen();
	}

}
