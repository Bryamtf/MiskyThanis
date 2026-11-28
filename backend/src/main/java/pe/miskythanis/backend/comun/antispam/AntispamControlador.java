package pe.miskythanis.backend.comun.antispam;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.miskythanis.backend.comun.antispam.FormularioAntispam.TokenFormulario;

@RestController
class AntispamControlador {

	private final FormularioAntispam formulario;

	AntispamControlador(FormularioAntispam formulario) {
		this.formulario = formulario;
	}

	/**
	 * Público. El frontend lo pide al abrir el checkout, el registro o la consulta de
	 * pedido, y manda el token en el encabezado {@code X-Formulario} al enviarlo.
	 */
	@GetMapping("/api/v1/antispam/formulario")
	ResponseEntity<TokenFormulario> token() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(formulario.emitir());
	}

}
