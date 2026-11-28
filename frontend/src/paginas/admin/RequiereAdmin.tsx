import type { ReactNode } from "react"
import { Link } from "react-router"

import { useSesion } from "@/api/sesion"
import { RequiereSesion } from "@/components/RequiereSesion"
import { Button } from "@/components/ui/button"

/** El panel es solo del admin. Sin sesión lleva al login; un cliente ve "No tienes acceso". */
export function RequiereAdmin({ children }: { children: ReactNode }) {
  return (
    <RequiereSesion>
      <SoloAdmin>{children}</SoloAdmin>
    </RequiereSesion>
  )
}

function SoloAdmin({ children }: { children: ReactNode }) {
  const rol = useSesion((s) => s.usuario?.rol)
  if (rol === "ADMIN") return children
  return (
    <main className="mx-auto flex min-h-dvh max-w-md flex-col items-center justify-center gap-4 px-4 text-center">
      <h1 className="text-3xl font-semibold">No tienes acceso</h1>
      <p className="text-muted-foreground">Esta parte es solo para la administración de la tienda.</p>
      <Button asChild>
        <Link to="/">Volver a la tienda</Link>
      </Button>
    </main>
  )
}
