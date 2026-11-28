import { useQuery } from "@tanstack/react-query"
import { CheckCircle2Icon, MessageCircleIcon } from "lucide-react"
import { useEffect } from "react"
import { Link, useParams } from "react-router"

import { mensajeDeError } from "@/api/errores"
import { consultaSeguimiento } from "@/api/pedidos"
import { Button } from "@/components/ui/button"
import { Skeleton } from "@/components/ui/skeleton"
import { abrirWhatsapp, textoDeWhatsapp } from "@/lib/whatsapp"
import { claveWhatsappPendiente } from "@/paginas/tienda/checkout/solicitud"
import { ResumenItems } from "@/paginas/tienda/seguimiento/ResumenItems"

/**
 * Pantalla después de enviar el pedido. Al llegar desde el checkout abre WhatsApp una sola
 * vez; si el cliente vuelve con "atrás" (o WhatsApp no abrió), ve su código y puede
 * reenviarlo.
 */
export function PedidoEnviado() {
  const { token = "" } = useParams()
  const pedido = useQuery(consultaSeguimiento(token))

  useEffect(() => {
    const clave = claveWhatsappPendiente(token)
    const enlace = sessionStorage.getItem(clave)
    if (enlace) {
      sessionStorage.removeItem(clave)
      abrirWhatsapp(enlace)
    }
  }, [token])

  if (pedido.isPending) return <Skeleton className="mx-auto h-96 max-w-lg rounded-2xl" />
  if (pedido.isError) return <p className="py-10 text-center text-muted-foreground">{mensajeDeError(pedido.error)}</p>

  const datos = pedido.data
  const mensaje = textoDeWhatsapp(datos.whatsappUrl)
  return (
    <section className="mx-auto flex max-w-lg flex-col gap-5">
      <div className="flex flex-col items-center gap-2 text-center">
        <CheckCircle2Icon aria-hidden="true" className="size-12 text-verde-500" />
        <h1 className="text-3xl font-semibold">¡Pedido {datos.codigo} recibido!</h1>
        <p className="text-muted-foreground">
          {datos.whatsappUrl
            ? "Envíanos el mensaje por WhatsApp para confirmarlo."
            : "Ya lo estamos revisando. Te avisaremos por WhatsApp."}
        </p>
      </div>

      {datos.whatsappUrl && (
        <Button asChild size="lg" className="h-12 text-base">
          <a href={datos.whatsappUrl}>
            <MessageCircleIcon aria-hidden="true" /> Abrir WhatsApp
          </a>
        </Button>
      )}

      {mensaje && (
        <details className="rounded-xl border border-borde bg-white p-4">
          <summary className="cursor-pointer font-semibold">Mensaje que se enviará</summary>
          <p className="mt-3 text-sm whitespace-pre-line text-muted-foreground">{mensaje}</p>
        </details>
      )}

      <div className="rounded-2xl border border-borde bg-white p-5">
        <ResumenItems pedido={datos} />
      </div>

      <div className="flex flex-col gap-2 sm:flex-row">
        <Button asChild variant="secondary" className="h-11 flex-1">
          <Link to={`/seguimiento/${token}`}>Ver seguimiento</Link>
        </Button>
        <Button asChild variant="ghost" className="h-11 flex-1">
          <Link to="/">Volver a la tienda</Link>
        </Button>
      </div>
      <p className="text-center text-xs text-muted-foreground">
        Guarda el enlace de seguimiento: con él ves en qué va tu pedido.
      </p>
    </section>
  )
}
