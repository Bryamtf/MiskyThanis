package pe.miskythanis.backend.pedidos;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import pe.miskythanis.backend.clientes.ClientesUnidos;
import pe.miskythanis.backend.pedidos.datos.PedidoRepositorio;

/** Al unir dos clientes, sus pedidos pasan al que queda. Corre dentro de la transacción del admin. */
@Component
class UnionDeClientes {

	private static final Logger log = LoggerFactory.getLogger(UnionDeClientes.class);

	private final PedidoRepositorio pedidos;

	UnionDeClientes(PedidoRepositorio pedidos) {
		this.pedidos = pedidos;
	}

	@EventListener
	void alUnir(ClientesUnidos evento) {
		var movidos = pedidos.moverDeCliente(evento.origenId(), evento.destinoId());
		log.info("Clientes unidos: {} pedidos pasaron del cliente {} al {}", movidos, evento.origenId(),
				evento.destinoId());
	}

}
