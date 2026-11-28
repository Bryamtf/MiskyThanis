import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { MessageCircleIcon, XCircleIcon } from "lucide-react"
import { useState } from "react"
import { Link, useParams } from "react-router"
import { toast } from "sonner"

import { ErrorApi, mensajeDeError } from "@/api/errores"
import { cancelarPedido, consultaSeguimiento } from "@/api/pedidos"
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogTrigger,
} from "@/components/ui/alert-dialog"
import { Button } from "@/components/ui/button"
import { Label } from "@/components/ui/label"
import { Skeleton } from "@/components/ui/skeleton"
import { Textarea } from "@/components/ui/textarea"
import { fechaHora } from "@/lib/formato"
import { PasosSeguimiento } from "@/paginas/tienda/seguimiento/PasosSeguimiento"
import { ResumenItems } from "@/paginas/tienda/seguimiento/ResumenItems"

/** Página pública del enlace secreto. No muestra la dirección ni el celular completo. */
export function Seguimiento() {
  const { token = "" } = useParams()
  const pedido = useQuery(consultaSeguimiento(token))

  if (pedido.isPending) return <Skeleton className="mx-auto h-96 max-w-lg rounded-2xl" />
  if (pedido.isError) {
    const noExiste = pedido.error instanceof ErrorApi && pedido.error.estado === 404
    return (
      <section className="mx-auto flex max-w-lg flex-col items-center gap-3 py-10 text-center">
        <p className="text-muted-foreground">{mensajeDeError(pedido.error)}</p>
        {noExiste && (
          <Button asChild variant="secondary">
            <Link to="/seguimiento">Consultar con mi código y celular</Link>
          </Button>
        )}
      </section>
    )
  }

  const datos = pedido.data
  return (
    <section className="mx-auto flex max-w-lg flex-col gap-5">
      <div>
        <p className="text-sm text-muted-foreground">Pedido de {datos.nombre}</p>
        <h1 className="text-3xl font-semibold">{datos.codigo}</h1>
        <p className="text-sm text-muted-foreground">
          Hecho el {fechaHora(datos.creadoEn)} · Celular {datos.telefono}
        </p>
      </div>

      {datos.estado === "CANCELADO" ? (
        <div role="status" className="flex gap-3 rounded-2xl border border-fresa/30 bg-fresa/10 p-4">
          <XCircleIcon aria-hidden="true" className="size-6 shrink-0 text-fresa" />
          <div>
            <p className="font-bold text-texto">Pedido cancelado</p>
            <p className="text-sm text-muted-foreground">
              {datos.motivoCancelacion ?? "Se canceló este pedido."}
              {datos.canceladoEn ? ` · ${fechaHora(datos.canceladoEn)}` : ""}
            </p>
          </div>
        </div>
      ) : (
        <div className="rounded-2xl border border-borde bg-white p-5">
          <PasosSeguimiento pedido={datos} />
        </div>
      )}

      <div className="rounded-2xl border border-borde bg-white p-5">
        <ResumenItems pedido={datos} />
      </div>

      <div className="flex flex-col gap-2">
        {datos.whatsappUrl && (
          <Button asChild className="h-11">
            <a href={datos.whatsappUrl}>
              <MessageCircleIcon aria-hidden="true" /> Reenviar mi pedido por WhatsApp
            </a>
          </Button>
        )}
        {datos.contactoTiendaUrl && (
          <Button asChild variant="secondary" className="h-11">
            <a href={datos.contactoTiendaUrl} target="_blank" rel="noopener">
              Escribir a la tienda sobre este pedido
            </a>
          </Button>
        )}
        {datos.puedeCancelar && <CancelarPedido token={token} />}
      </div>
    </section>
  )
}

function CancelarPedido({ token }: { token: string }) {
  const consultas = useQueryClient()
  const [motivo, setMotivo] = useState("")
  const cancelar = useMutation({
    mutationFn: () => cancelarPedido(token, motivo),
    onSuccess: (pedido) => {
      consultas.setQueryData(consultaSeguimiento(token).queryKey, pedido)
      toast.success("Cancelamos tu pedido.")
    },
    onError: (error) => {
      toast.error(mensajeDeError(error))
      void consultas.invalidateQueries({ queryKey: consultaSeguimiento(token).queryKey })
    },
  })

  return (
    <AlertDialog>
      <AlertDialogTrigger asChild>
        <Button variant="ghost" className="h-11 text-fresa hover:text-fresa">
          Cancelar mi pedido
        </Button>
      </AlertDialogTrigger>
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>¿Cancelar tu pedido?</AlertDialogTitle>
          <AlertDialogDescription>
            Solo se puede mientras no lo hayamos confirmado. Si cambias de opinión, haz un pedido nuevo.
          </AlertDialogDescription>
        </AlertDialogHeader>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="motivo-cancelacion">Motivo (opcional)</Label>
          <Textarea
            id="motivo-cancelacion"
            value={motivo}
            maxLength={300}
            onChange={(evento) => setMotivo(evento.target.value)}
            rows={2}
          />
        </div>
        <AlertDialogFooter>
          <AlertDialogCancel>No, mantenerlo</AlertDialogCancel>
          <AlertDialogAction
            className="bg-fresa text-white hover:bg-fresa/90"
            disabled={cancelar.isPending}
            onClick={() => cancelar.mutate()}
          >
            Sí, cancelar
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
