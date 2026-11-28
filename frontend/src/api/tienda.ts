import { queryOptions } from "@tanstack/react-query"

import { claves } from "@/app/consultas"
import { api } from "@/api/cliente"
import type { Distrito, EstadoTienda } from "@/api/tipos"

/** Abierta o cerrada, hasta cuándo, y el pedido mínimo. Público. */
export const consultaEstadoTienda = queryOptions({
  queryKey: claves.estadoTienda,
  queryFn: ({ signal }) => api.get<EstadoTienda>("/tienda/estado", { senal: signal }),
  refetchInterval: 60_000, // cambia con el horario: se revisa cada minuto
})

/** Distritos a los que se entrega (lista del checkout). Público. */
export const consultaDistritos = queryOptions({
  queryKey: claves.distritos,
  queryFn: ({ signal }) => api.get<Distrito[]>("/distritos", { senal: signal }),
  staleTime: 10 * 60_000,
})
