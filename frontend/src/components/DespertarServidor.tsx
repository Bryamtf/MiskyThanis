import { useQuery } from "@tanstack/react-query"
import { Loader2Icon } from "lucide-react"
import { useEffect, useState, type ReactNode } from "react"

import { ErrorRed } from "@/api/errores"
import { restaurarSesion } from "@/api/sesion"
import { consultaEstadoTienda } from "@/api/tienda"
import { Button } from "@/components/ui/button"

/** Antes de esto no se muestra nada: si el servidor está despierto, la espera no se nota. */
const ESPERA_ANTES_DE_AVISAR_MS = 800

/** Render gratis apaga el servidor sin uso y tarda hasta un minuto en despertar. */
const INTENTOS = 30
const PAUSA_ENTRE_INTENTOS_MS = 3_000

/**
 * Espera a que el backend responda antes de mostrar la app. Mientras Render despierta el
 * servidor muestra "Cargando la tienda…" (docs/fase1-diseno.md, sección 2). Cuando responde,
 * recupera la sesión si la cookie sigue vigente.
 */
export function DespertarServidor({ children }: { children: ReactNode }) {
  const estado = useQuery({
    ...consultaEstadoTienda,
    retry: (intentos, error) => error instanceof ErrorRed && intentos < INTENTOS,
    retryDelay: PAUSA_ENTRE_INTENTOS_MS,
  })
  const [avisar, setAvisar] = useState(false)

  useEffect(() => {
    const temporizador = setTimeout(() => setAvisar(true), ESPERA_ANTES_DE_AVISAR_MS)
    return () => clearTimeout(temporizador)
  }, [])

  const listo = estado.isSuccess || (estado.isError && !(estado.error instanceof ErrorRed))
  useEffect(() => {
    if (listo) void restaurarSesion()
  }, [listo])

  if (listo) return children
  if (estado.isError) {
    return (
      <Pantalla>
        <p className="text-lg font-semibold text-verde-900">No pudimos abrir la tienda</p>
        <p className="text-muted-foreground">Revisa tu conexión a internet e inténtalo de nuevo.</p>
        <Button onClick={() => void estado.refetch()}>Reintentar</Button>
      </Pantalla>
    )
  }
  if (!avisar) return <div className="min-h-dvh bg-background" />
  return (
    <Pantalla>
      <Loader2Icon aria-hidden="true" className="size-8 animate-spin text-verde-700" />
      <p className="text-lg font-semibold text-verde-900" role="status">
        Cargando la tienda…
      </p>
      <p className="max-w-xs text-sm text-muted-foreground">
        Si es la primera visita del día puede tardar hasta un minuto. ¡Gracias por esperar!
      </p>
    </Pantalla>
  )
}

function Pantalla({ children }: { children: ReactNode }) {
  return (
    <main className="flex min-h-dvh flex-col items-center justify-center gap-4 bg-background px-4 text-center">
      <p className="font-heading text-3xl font-semibold text-verde-900">Misky Thani's</p>
      <p className="font-script text-2xl text-durazno">Unidos en familia, unidos en cada cucharada</p>
      <div className="mt-4 flex flex-col items-center gap-3">{children}</div>
    </main>
  )
}
