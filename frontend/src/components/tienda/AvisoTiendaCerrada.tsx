import { useQuery } from "@tanstack/react-query"
import { ClockIcon } from "lucide-react"

import { consultaEstadoTienda } from "@/api/tienda"
import { proximaApertura } from "@/lib/formato"

/** Con la tienda cerrada se puede mirar y armar el carrito, pero no enviar el pedido. */
export function AvisoTiendaCerrada() {
  const { data: estado } = useQuery(consultaEstadoTienda)
  if (!estado || estado.abierta) return null
  return (
    <div role="status" className="border-b border-mango/40 bg-mango/15">
      <p className="mx-auto flex max-w-5xl items-center gap-2 px-4 py-2 text-sm text-texto">
        <ClockIcon aria-hidden="true" className="size-4 shrink-0" />
        <span>
          La tienda está cerrada en este momento. Puedes ver el catálogo y armar tu pedido
          {estado.proximaApertura ? `; abrimos ${proximaApertura(estado.proximaApertura)}.` : "."}
        </span>
      </p>
    </div>
  )
}
