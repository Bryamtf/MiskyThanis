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
