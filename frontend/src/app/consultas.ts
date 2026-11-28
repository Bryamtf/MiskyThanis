import { QueryClient } from "@tanstack/react-query"

import { ErrorRed } from "@/api/errores"

/**
 * Caché de datos del servidor (TanStack Query). Solo se reintenta cuando no hubo
 * respuesta (ErrorRed): un 4xx del backend es definitivo y reintentarlo no lo arregla.
 */
export const clienteConsultas = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      refetchOnWindowFocus: false,
      retry: (intentos, error) => error instanceof ErrorRed && intentos < 2,
    },
    mutations: {
      retry: false,
    },
  },
})

/** Claves de caché compartidas entre pantallas. */
export const claves = {
  estadoTienda: ["tienda", "estado"] as const,
  distritos: ["distritos"] as const,
}
