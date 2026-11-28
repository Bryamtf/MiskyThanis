import { queryOptions } from "@tanstack/react-query"

import { api } from "@/api/cliente"
import type {
  CarritoValidado,
  ConsultaRespuesta,
  ContactoCuenta,
  PedidoCreado,
  PedidoSolicitud,
  SeguimientoVista,
} from "@/api/tipos"

export interface LineaCarrito {
  varianteId: number
  cantidad: number
}

/**
 * Precios, disponibilidad, pedido mínimo y si la tienda está abierta, recalculados por
 * el backend. La clave incluye las líneas: cambia el carrito → se vuelve a validar.
 */
export function consultaCarritoValidado(lineas: LineaCarrito[]) {
  return queryOptions({
    queryKey: ["carrito", "validado", lineas],
    queryFn: ({ signal }) => api.post<CarritoValidado>("/carrito/validar", { items: lineas }, { senal: signal }),
    enabled: lineas.length > 0,
    staleTime: 0,
    placeholderData: (anterior) => anterior, // mientras revalida, se sigue viendo el resultado anterior
  })
}

export function crearPedido(pedido: PedidoSolicitud, encabezados: Record<string, string>) {
  return api.post<PedidoCreado>("/pedidos", pedido, { encabezados })
}

export function consultaSeguimiento(token: string) {
  return queryOptions({
    queryKey: ["pedido", "seguimiento", token],
    queryFn: ({ signal }) =>
      api.get<SeguimientoVista>(`/pedidos/seguimiento/${encodeURIComponent(token)}`, { senal: signal }),
    refetchInterval: 60_000, // el admin puede confirmarlo en cualquier momento
  })
}

export function cancelarPedido(token: string, motivo?: string) {
  return api.post<SeguimientoVista>(`/pedidos/seguimiento/${encodeURIComponent(token)}/cancelar`, {
    motivo: motivo?.trim() || undefined,
  })
}

export function consultarPedido(codigo: string, telefono: string, encabezados: Record<string, string>) {
  return api.post<ConsultaRespuesta>("/pedidos/consultar", { codigo: codigo.trim(), telefono }, { encabezados })
}

/** Celular y dirección de la cuenta, para precargar el checkout (solo con sesión). */
export const consultaContactoCuenta = queryOptions({
  queryKey: ["me", "contacto"],
  queryFn: ({ signal }) => api.get<ContactoCuenta>("/me/contacto", { senal: signal }),
})
