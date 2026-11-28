import { useQuery } from "@tanstack/react-query"

import { consultaEstadoTienda } from "@/api/tienda"
import { soles } from "@/lib/formato"

/** Portada. El catálogo, el carrito y el checkout llegan en la etapa F2. */
export function Inicio() {
  const { data: estado } = useQuery(consultaEstadoTienda)

  return (
    <section className="flex flex-col items-center gap-4 py-12 text-center">
      <h1 className="text-4xl font-semibold sm:text-5xl">Bienvenido a Misky Thani's</h1>
      <p className="max-w-md text-lg text-muted-foreground">
        Elige tus sabores, envía tu pedido por WhatsApp y coordinamos el delivery contigo.
      </p>
      {estado && Number(estado.pedidoMinimo) > 0 && (
        <p className="text-sm text-muted-foreground">Pedido mínimo: {soles(estado.pedidoMinimo)}</p>
      )}
      <p className="mt-6 rounded-xl bg-verde-100 px-4 py-3 text-sm text-verde-900">
        Muy pronto vas a poder ver el catálogo y hacer tu pedido aquí.
      </p>
    </section>
  )
}
