package pe.miskythanis.backend.pedidos;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import pe.miskythanis.backend.configuracion.ConfiguracionTienda;
import pe.miskythanis.backend.pedidos.datos.PedidoHistorial;
import pe.miskythanis.backend.pedidos.datos.PedidoHistorialRepositorio;
import pe.miskythanis.backend.pedidos.datos.PedidoRepositorio;

/**
 * Cancela los pedidos que siguen {@code PENDIENTE} después de las horas configuradas
 * ({@code horas_expiracion_pendiente}). Corre cada 15 minutos y también poco después de
 * arrancar, así se pone al día cuando Render despierta el servidor.
 */
@Component
class ExpiracionPedidos {

	static final String MOTIVO = "Expirado sin confirmar";

	private static final Logger log = LoggerFactory.getLogger(ExpiracionPedidos.class);

	private final PedidoRepositorio pedidos;
	private final PedidoHistorialRepositorio historial;
	private final ConfiguracionTienda configuracion;
	private final TransactionTemplate transaccion;
	private final Clock reloj;

	ExpiracionPedidos(PedidoRepositorio pedidos, PedidoHistorialRepositorio historial,
			ConfiguracionTienda configuracion, TransactionTemplate transaccion, Clock reloj) {
		this.pedidos = pedidos;
		this.historial = historial;
		this.configuracion = configuracion;
		this.transaccion = transaccion;
		this.reloj = reloj;
	}

	@Scheduled(fixedDelayString = "${app.pedidos.intervalo-expiracion:PT15M}", initialDelayString = "PT30S")
	void ejecutar() {
		var cancelados = cancelarVencidos();
		if (cancelados > 0) {
			log.info("Se cancelaron {} pedidos pendientes por expiración", cancelados);
		}
	}

	/** Cada pedido en su propia transacción: si uno falla, los demás igual se cancelan. */
	int cancelarVencidos() {
		var horas = configuracion.ajustes().horasExpiracionPendiente();
		var limite = OffsetDateTime.now(reloj).minus(Duration.ofHours(horas));
		var cancelados = 0;
		for (var id : pedidos.idsCreadosAntesDe(EstadoPedido.PENDIENTE, limite)) {
			try {
				Boolean hecho = transaccion.execute(estado -> cancelar(id, limite));
				if (Boolean.TRUE.equals(hecho)) {
					cancelados++;
				}
			} catch (RuntimeException e) {
				log.warn("No se pudo cancelar por expiración el pedido {}", id, e);
			}
		}
		return cancelados;
	}

	private boolean cancelar(Long id, OffsetDateTime limite) {
		var pedido = pedidos.bloquear(id).orElse(null);
		// Pudo confirmarse mientras tanto: se vuelve a revisar con la fila bloqueada.
		if (pedido == null || pedido.getEstado() != EstadoPedido.PENDIENTE || !pedido.getCreadoEn().isBefore(limite)) {
			return false;
		}
		var ahora = OffsetDateTime.now(reloj);
		pedido.cancelar(MOTIVO, CanceladoPor.SISTEMA, ahora);
		historial.save(new PedidoHistorial(id, EstadoPedido.PENDIENTE, EstadoPedido.CANCELADO, null, MOTIVO, ahora));
		return true;
	}

}
