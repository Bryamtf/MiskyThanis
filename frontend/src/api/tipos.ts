/**
 * Nombres cortos para los tipos de la API. Salen de `esquema.d.ts`, que se genera del
 * OpenAPI del backend con `npm run api:tipos` (con el backend corriendo): si cambia un
 * DTO en Java, se regenera y TypeScript marca lo que haya que ajustar.
 */
import type { components } from "@/api/esquema"

type Esquemas = components["schemas"]

// Cuenta
export type PerfilUsuario = Esquemas["PerfilUsuario"]
export type SesionRespuesta = Esquemas["SesionRespuesta"]
export type ContactoCuenta = Esquemas["ContactoCuenta"]

// Tienda
export type EstadoTienda = Esquemas["EstadoTiendaRespuesta"]
export type Distrito = Esquemas["DistritoVista"]
export type TokenFormulario = Esquemas["TokenFormulario"]

// Catálogo
export type CategoriaPublica = Esquemas["CategoriaPublica"]
export type ProductoTarjeta = Esquemas["ProductoTarjeta"]
export type PaginaProductos = Esquemas["PaginaProductoTarjeta"]
export type ProductoDetalle = Esquemas["ProductoDetalle"]
export type VariantePublica = Esquemas["VariantePublica"]
export type Disponibilidad = VariantePublica["disponibilidad"]

// Carrito y pedidos
export type CarritoValidado = Esquemas["CarritoValidado"]
export type ItemValidado = Esquemas["ItemValidado"]
export type ProblemaItem = ItemValidado["problemas"][number]
export type PedidoSolicitud = Esquemas["PedidoSolicitud"]
export type PedidoCreado = Esquemas["PedidoCreado"]
export type SeguimientoVista = Esquemas["SeguimientoVista"]
export type EstadoPedido = SeguimientoVista["estado"]
export type ConsultaRespuesta = Esquemas["ConsultaRespuesta"]

// Mi cuenta
export type MiPedidoResumen = Esquemas["MiPedidoResumen"]
export type PaginaMisPedidos = Esquemas["PaginaMiPedidoResumen"]
export type MiPedidoDetalle = Esquemas["MiPedidoDetalle"]

// Panel de administración
export type DashboardVista = Esquemas["DashboardVista"]
export type VentaDia = Esquemas["VentaDia"]
export type PedidoResumenAdmin = Esquemas["PedidoResumenAdmin"]
export type PaginaPedidosAdmin = Esquemas["PaginaPedidoResumenAdmin"]
export type PedidoDetalleAdmin = Esquemas["PedidoDetalleAdmin"]
export type AccionPedido = PedidoDetalleAdmin["acciones"][number]
export type AccionStock = NonNullable<Esquemas["CancelacionAdminSolicitud"]["accionStock"]>
export type ProductoResumenAdmin = Esquemas["ProductoResumenAdmin"]
export type PaginaProductosAdmin = Esquemas["PaginaProductoResumenAdmin"]
export type ProductoAdmin = Esquemas["ProductoAdmin"]
export type VarianteAdmin = Esquemas["VarianteAdmin"]
export type ProductoSolicitud = Esquemas["ProductoSolicitud"]
export type VarianteSolicitud = Esquemas["VarianteSolicitud"]
export type CategoriaAdmin = Esquemas["CategoriaAdmin"]
export type SaborAdmin = Esquemas["SaborAdmin"]
export type PresentacionAdmin = Esquemas["PresentacionAdmin"]
export type StockVariante = Esquemas["StockVariante"]
export type MovimientoVista = Esquemas["MovimientoVista"]
export type PaginaMovimientos = Esquemas["PaginaMovimientoVista"]
export type TipoMovimiento = Esquemas["MovimientoSolicitud"]["tipo"]
export type ClienteResumenAdmin = Esquemas["ClienteResumenAdmin"]
export type PaginaClientesAdmin = Esquemas["PaginaClienteResumenAdmin"]
export type ClienteDetalleAdmin = Esquemas["ClienteDetalleAdmin"]
export type MetricasCliente = Esquemas["MetricasVista"]
export type AjustesTienda = Esquemas["AjustesTienda"]
export type Horario = Esquemas["Horario"]
export type Tramo = Esquemas["Tramo"]
export type ModoTienda = AjustesTienda["modoTienda"]
