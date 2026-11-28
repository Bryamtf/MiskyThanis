import type { ReactNode } from "react"
import { Navigate, useLocation } from "react-router"

import { useSesion } from "@/api/sesion"
import { Skeleton } from "@/components/ui/skeleton"
import { enlaceIngresar } from "@/lib/volver"

/**
 * Solo con sesión. Mientras se recupera la sesión al abrir la página se espera; sin
 * sesión lleva al login y, al entrar, vuelve aquí.
 */
export function RequiereSesion({ children }: { children: ReactNode }) {
  const estado = useSesion((s) => s.estado)
  const { pathname, search } = useLocation()
  if (estado === "cargando") return <Skeleton className="mx-auto h-96 max-w-3xl rounded-3xl" />
  if (estado === "anonimo") return <Navigate to={enlaceIngresar(pathname + search)} replace />
  return children
}
