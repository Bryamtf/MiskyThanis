package pe.miskythanis.backend.pedidos;

import org.springframework.stereotype.Component;

import pe.miskythanis.backend.configuracion.ConfiguracionTienda;
import pe.miskythanis.backend.configuracion.Distritos;
import pe.miskythanis.backend.pedidos.VistasPedidos.ItemPedidoVista;
import pe.miskythanis.backend.pedidos.VistasPedidos.MiPedidoDetalle;
import pe.miskythanis.backend.pedidos.VistasPedidos.MiPedidoResumen;
import pe.miskythanis.backend.pedidos.VistasPedidos.SeguimientoVista;
import pe.miskythanis.backend.pedidos.datos.Pedido;

/** Arma las vistas que ve el cliente (seguimiento y Mis pedidos). */
@Component
class ConversorPedidos {

	private final Distritos distritos;
	private final ConfiguracionTienda configuracion;
	private final TextosPedido textos;

	ConversorPedidos(Distritos distritos, ConfiguracionTienda configuracion, TextosPedido textos) {
		this.distritos = distritos;
		this.configuracion = configuracion;
		this.textos = textos;
	}

	SeguimientoVista seguimiento(Pedido p) {
		var whatsappTienda = configuracion.ajustes().whatsappTienda();
		var distrito = distritos.nombre(p.getDistritoId());
		var pendiente = p.getEstado() == EstadoPedido.PENDIENTE;
		var items = p.getItems().stream()
				.map(i -> new ItemPedidoVista(i.getVarianteId(), i.getNombreProducto(), i.getDescripcionVariante(),
						i.getPrecioUnitario(), i.getCantidad(), i.getSubtotal()))
				.toList();
		return new SeguimientoVista(p.getCodigo(), p.getEstado(), TextosPedido.primerNombre(p.getNombreContacto()),
				TextosPedido.enmascarar(p.getTelefonoContacto()), distrito, items, p.getSubtotal(), p.getTotal(),
				p.getCreadoEn(), p.getConfirmadoEn(), p.getEnCaminoEn(), p.getEntregadoEn(), p.getCanceladoEn(),
				p.getCanceladoPor(), p.getMotivoCancelacion(), pendiente,
				pendiente ? textos.whatsappPedido(p, distrito, whatsappTienda) : null,
				textos.whatsappConsulta(p, whatsappTienda));
	}

	MiPedidoResumen resumen(Pedido p) {
		var items = p.getItems();
		return new MiPedidoResumen(p.getCodigo(), p.getEstado(), p.getTotal(), p.unidades(),
				items.isEmpty() ? null : items.getFirst().nombreCompleto(), items.size(), p.getCreadoEn());
	}

	MiPedidoDetalle detalle(Pedido p) {
		return new MiPedidoDetalle(seguimiento(p), p.getDireccion(), p.getReferencia(), p.getNota(),
				p.getTokenSeguimiento());
	}

}
