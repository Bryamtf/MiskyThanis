package pe.miskythanis.backend.pedidos;

import java.util.Locale;
import java.util.Objects;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.miskythanis.backend.clientes.Clientes;
import pe.miskythanis.backend.comun.error.RecursoNoEncontrado;
import pe.miskythanis.backend.comun.web.Pagina;
import pe.miskythanis.backend.pedidos.VistasPedidos.MiPedidoDetalle;
import pe.miskythanis.backend.pedidos.VistasPedidos.MiPedidoResumen;
import pe.miskythanis.backend.pedidos.datos.Pedido;
import pe.miskythanis.backend.pedidos.datos.PedidoRepositorio;

/**
 * "Mis pedidos": los hechos con la sesión y, si la cuenta ya tiene su cliente enlazado,
 * también los de invitado con su celular que el admin confirmó. Un pedido de invitado
 * sin confirmar nunca aparece en una cuenta.
 */
@Service
@Transactional(readOnly = true)
public class MisPedidos {

	private final PedidoRepositorio pedidos;
	private final Clientes clientes;
	private final ConversorPedidos conversor;

	MisPedidos(PedidoRepositorio pedidos, Clientes clientes, ConversorPedidos conversor) {
		this.pedidos = pedidos;
		this.clientes = clientes;
		this.conversor = conversor;
	}

	public Pagina<MiPedidoResumen> listar(Long usuarioId, Pageable pagina) {
		var cliente = clientes.enlazadoA(usuarioId);
		var resultado = cliente.isPresent()
				? pedidos.deCuenta(usuarioId, cliente.get(), pagina)
				: pedidos.findByUsuarioIdOrderByCreadoEnDescIdDesc(usuarioId, pagina);
		return Pagina.de(resultado, conversor::resumen);
	}

	public MiPedidoDetalle detalle(Long usuarioId, String codigo) {
		var pedido = pedidos.findByCodigo(codigo.trim().toUpperCase(Locale.ROOT))
				.filter(p -> esSuyo(p, usuarioId))
				.orElseThrow(() -> new RecursoNoEncontrado("No encontramos ese pedido en tu cuenta."));
		return conversor.detalle(pedido);
	}

	private boolean esSuyo(Pedido p, Long usuarioId) {
		if (usuarioId.equals(p.getUsuarioId())) {
			return true;
		}
		return p.getConfirmadoEn() != null
				&& clientes.enlazadoA(usuarioId).map(c -> Objects.equals(c, p.getClienteId())).orElse(false);
	}

}
