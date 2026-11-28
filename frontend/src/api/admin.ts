import { infiniteQueryOptions, queryOptions } from "@tanstack/react-query"

import { api } from "@/api/cliente"
import type {
  AccionStock,
  AjustesTienda,
  CategoriaAdmin,
  ClienteDetalleAdmin,
  DashboardVista,
  Distrito,
  EstadoPedido,
  MovimientoVista,
  PaginaClientesAdmin,
  PaginaMovimientos,
  PaginaPedidosAdmin,
  PaginaProductosAdmin,
  PedidoDetalleAdmin,
  PresentacionAdmin,
  ProductoAdmin,
  ProductoSolicitud,
  SaborAdmin,
  StockVariante,
  TipoMovimiento,
  VarianteAdmin,
  VarianteSolicitud,
} from "@/api/tipos"

/**
 * Llamadas del panel. Todo va bajo la clave "admin": tras un cambio se invalida lo
 * necesario. No hay revisión periódica (el aviso de pedidos nuevos llega por correo);
 * los datos se refrescan al volver a la pestaña y al navegar.
 */
const ADMIN = ["admin"] as const
const alVolver = { refetchOnWindowFocus: true } as const

export const claveAdmin = {
  todo: ADMIN,
  dashboard: [...ADMIN, "dashboard"] as const,
  pedidos: [...ADMIN, "pedidos"] as const,
  pedido: (id: number) => [...ADMIN, "pedidos", "detalle", id] as const,
  productos: [...ADMIN, "productos"] as const,
  producto: (id: number) => [...ADMIN, "productos", "detalle", id] as const,
  stock: [...ADMIN, "stock"] as const,
  clientes: [...ADMIN, "clientes"] as const,
  cliente: (id: number) => [...ADMIN, "clientes", "detalle", id] as const,
  configuracion: [...ADMIN, "configuracion"] as const,
  listas: [...ADMIN, "listas"] as const,
}

// --- Resumen ----------------------------------------------------------------------

export const consultaDashboard = queryOptions({
  queryKey: claveAdmin.dashboard,
  queryFn: ({ signal }) => api.get<DashboardVista>("/admin/dashboard", { senal: signal }),
  ...alVolver,
})

// --- Pedidos ------------------------------------------------------------------------

export interface FiltroPedidos {
  estado: EstadoPedido | null
  q: string
  desde: string
  hasta: string
  clienteId?: number
}

export function consultaPedidosAdmin(filtro: FiltroPedidos) {
  return infiniteQueryOptions({
    queryKey: [...claveAdmin.pedidos, "lista", filtro],
    queryFn: ({ pageParam, signal }) =>
      api.get<PaginaPedidosAdmin>("/admin/pedidos", {
        consulta: { ...filtro, page: pageParam, size: 20 },
        senal: signal,
      }),
    initialPageParam: 0,
    getNextPageParam: (ultima) => (ultima.pagina + 1 < ultima.totalPaginas ? ultima.pagina + 1 : undefined),
    ...alVolver,
  })
}

export function consultaPedidoAdmin(id: number) {
  return queryOptions({
    queryKey: claveAdmin.pedido(id),
    queryFn: ({ signal }) => api.get<PedidoDetalleAdmin>(`/admin/pedidos/${id}`, { senal: signal }),
    ...alVolver,
  })
}

export type CambioEstado = "confirmar" | "en-camino" | "entregar"

export function cambiarEstadoPedido(id: number, cambio: CambioEstado) {
  return api.post<PedidoDetalleAdmin>(`/admin/pedidos/${id}/${cambio}`)
}

export function cancelarPedidoAdmin(id: number, motivo: string, accionStock?: AccionStock) {
  return api.post<PedidoDetalleAdmin>(`/admin/pedidos/${id}/cancelar`, { motivo, accionStock })
}

// --- Productos ----------------------------------------------------------------------

export function consultaProductosAdmin(q: string, categoriaId: number | null) {
  return infiniteQueryOptions({
    queryKey: [...claveAdmin.productos, "lista", { q, categoriaId }],
    queryFn: ({ pageParam, signal }) =>
      api.get<PaginaProductosAdmin>("/admin/productos", {
        consulta: { q, categoriaId, page: pageParam, size: 20 },
        senal: signal,
      }),
    initialPageParam: 0,
    getNextPageParam: (ultima) => (ultima.pagina + 1 < ultima.totalPaginas ? ultima.pagina + 1 : undefined),
  })
}

export function consultaProductoAdmin(id: number) {
  return queryOptions({
    queryKey: claveAdmin.producto(id),
    queryFn: ({ signal }) => api.get<ProductoAdmin>(`/admin/productos/${id}`, { senal: signal }),
  })
}

export const crearProducto = (datos: ProductoSolicitud) => api.post<ProductoAdmin>("/admin/productos", datos)
export const editarProducto = (id: number, datos: ProductoSolicitud) =>
  api.put<ProductoAdmin>(`/admin/productos/${id}`, datos)
export const activarProducto = (id: number, activo: boolean) =>
  api.patch<ProductoAdmin>(`/admin/productos/${id}/activo`, { activo })

export function subirImagen(productoId: number, archivo: File) {
  const formulario = new FormData()
  formulario.append("archivo", archivo)
  return api.post<unknown>(`/admin/productos/${productoId}/imagenes`, formulario)
}
export const ordenarImagenes = (productoId: number, ids: number[]) =>
  api.put<unknown>(`/admin/productos/${productoId}/imagenes/orden`, { ids })
export const borrarImagen = (productoId: number, imagenId: number) =>
  api.delete(`/admin/productos/${productoId}/imagenes/${imagenId}`)

export const crearVariante = (productoId: number, datos: VarianteSolicitud) =>
  api.post<VarianteAdmin>(`/admin/productos/${productoId}/variantes`, datos)
export const editarVariante = (id: number, datos: VarianteSolicitud) =>
  api.put<VarianteAdmin>(`/admin/variantes/${id}`, datos)
export const activarVariante = (id: number, activo: boolean) =>
  api.patch<VarianteAdmin>(`/admin/variantes/${id}/activo`, { activo })

// --- Stock ----------------------------------------------------------------------------

export function consultaStock(q: string) {
  return queryOptions({
    queryKey: [...claveAdmin.stock, "lista", q],
    queryFn: ({ signal }) => api.get<StockVariante[]>("/admin/stock", { consulta: { q }, senal: signal }),
    ...alVolver,
  })
}

export function consultaMovimientos(varianteId: number) {
  return queryOptions({
    queryKey: [...claveAdmin.stock, "movimientos", varianteId],
    queryFn: ({ signal }) =>
      api.get<PaginaMovimientos>(`/admin/variantes/${varianteId}/movimientos`, {
        consulta: { size: 10 },
        senal: signal,
      }),
  })
}

/** ENTRADA y MERMA con cantidad positiva; AJUSTE con la diferencia (+5, −2). */
export const registrarMovimiento = (varianteId: number, tipo: TipoMovimiento, cantidad: number, nota?: string) =>
  api.post<MovimientoVista>(`/admin/variantes/${varianteId}/stock`, { tipo, cantidad, nota: nota || undefined })

// --- Clientes ---------------------------------------------------------------------------

export type OrdenClientes = "ULTIMO_PEDIDO" | "GASTO" | "PEDIDOS" | "FRECUENCIA"

export function consultaClientesAdmin(q: string, orden: OrdenClientes, dormidos: boolean) {
  return infiniteQueryOptions({
    queryKey: [...claveAdmin.clientes, "lista", { q, orden, dormidos }],
    queryFn: ({ pageParam, signal }) =>
      api.get<PaginaClientesAdmin>("/admin/clientes", {
        consulta: { q, orden, dormidos: dormidos || undefined, page: pageParam, size: 20 },
        senal: signal,
      }),
    initialPageParam: 0,
    getNextPageParam: (ultima) => (ultima.pagina + 1 < ultima.totalPaginas ? ultima.pagina + 1 : undefined),
  })
}

export function consultaClienteAdmin(id: number) {
  return queryOptions({
    queryKey: claveAdmin.cliente(id),
    queryFn: ({ signal }) => api.get<ClienteDetalleAdmin>(`/admin/clientes/${id}`, { senal: signal }),
  })
}

export const editarCliente = (
  id: number,
  datos: { nombre: string; distritoId?: number; direccion?: string; referencia?: string },
) => api.put<ClienteDetalleAdmin>(`/admin/clientes/${id}`, datos)

export const cambiarCelularCliente = (id: number, telefono: string, unir: boolean) =>
  api.put<ClienteDetalleAdmin>(`/admin/clientes/${id}/telefono`, { telefono, unir })

// --- Configuración ------------------------------------------------------------------------

export const consultaAjustes = queryOptions({
  queryKey: claveAdmin.configuracion,
  queryFn: ({ signal }) => api.get<AjustesTienda>("/admin/configuracion", { senal: signal }),
})

export const guardarAjustes = (ajustes: AjustesTienda) => api.put<AjustesTienda>("/admin/configuracion", ajustes)

/** Las cuatro listas que se editan desde Configuración. */
export type TipoLista = "categorias" | "sabores" | "presentaciones" | "distritos"

export interface ElementoLista {
  id: number
  nombre: string
  activo: boolean
  orden?: number
}

export function consultaLista(tipo: TipoLista) {
  return queryOptions({
    queryKey: [...claveAdmin.listas, tipo],
    queryFn: ({ signal }) =>
      api.get<(CategoriaAdmin | SaborAdmin | PresentacionAdmin | Distrito)[]>(`/admin/${tipo}`, {
        senal: signal,
      }) as Promise<ElementoLista[]>,
  })
}

export const crearEnLista = (tipo: TipoLista, nombre: string) =>
  api.post<ElementoLista>(`/admin/${tipo}`, conOrden(tipo, { nombre }))
export const renombrarEnLista = (tipo: TipoLista, elemento: ElementoLista, nombre: string) =>
  api.put<ElementoLista>(`/admin/${tipo}/${elemento.id}`, conOrden(tipo, { nombre }, elemento.orden))
export const activarEnLista = (tipo: TipoLista, id: number, activo: boolean) =>
  api.patch<ElementoLista>(`/admin/${tipo}/${id}/activo`, { activo })

/** Categorías y presentaciones tienen orden; sabores y distritos no. */
function conOrden(tipo: TipoLista, datos: { nombre: string }, orden?: number) {
  return tipo === "categorias" || tipo === "presentaciones" ? { ...datos, orden: orden ?? 0 } : datos
}
