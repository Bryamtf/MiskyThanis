import { useQuery } from "@tanstack/react-query"

import { consultaEstadoTienda } from "@/api/tienda"
import { hora, proximaApertura } from "@/lib/formato"

/** "Abierto hasta las 20:00" o "Cerrado · abrimos mañana a las 09:00". */
export function EstadoTiendaChip() {
  const { data: estado } = useQuery(consultaEstadoTienda)
  if (!estado) return null

  if (estado.abierta) {
    return (
      <span className="inline-flex items-center gap-2 rounded-full bg-verde-100 px-3 py-1 text-sm font-semibold text-verde-900">
        <span aria-hidden="true" className="size-2 rounded-full bg-verde-500" />
        {estado.cierraA ? `Abierto hasta las ${hora(estado.cierraA)}` : "Abierto"}
      </span>
    )
  }
  return (
    <span className="inline-flex items-center gap-2 rounded-full bg-muted px-3 py-1 text-sm font-semibold text-texto">
      <span aria-hidden="true" className="size-2 rounded-full bg-fresa" />
      {estado.proximaApertura ? `Cerrado · abrimos ${proximaApertura(estado.proximaApertura)}` : "Cerrado por ahora"}
    </span>
  )
}
