import { useMutation, useQueryClient } from "@tanstack/react-query"
import { useState } from "react"
import { toast } from "sonner"

import { cambiarEstadoPedido, cancelarPedidoAdmin, claveAdmin, type CambioEstado } from "@/api/admin"
import { mensajeDeError } from "@/api/errores"
import type { AccionStock, EstadoPedido, PedidoDetalleAdmin } from "@/api/tipos"
import {
  AlertDialog,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "@/components/ui/alert-dialog"
import { Button } from "@/components/ui/button"
import { Label } from "@/components/ui/label"
import { Textarea } from "@/components/ui/textarea"
import { cn } from "@/lib/utils"

/** Lo mínimo de un pedido para actuar sobre él (sirve con el resumen o con el detalle). */
export interface PedidoParaAccion {
  id: number
  codigo: string
  estado: EstadoPedido
  stockSuficiente: boolean | null
  uniraHistorial?: boolean
}

const MENSAJE: Record<CambioEstado, string> = {
  confirmar: "confirmado. Se descontó el stock.",
  "en-camino": "marcado en camino.",
  entregar: "entregado. ¡Bien!",
}

/** Cambia el estado y refresca todo el panel (listas, resumen, stock, clientes). */
function useCambiarEstado() {
  const consultas = useQueryClient()
  return useMutation({
    mutationFn: ({ id, cambio }: { id: number; codigo: string; cambio: CambioEstado }) =>
      cambiarEstadoPedido(id, cambio),
    onSuccess: (detalle, { codigo, cambio }) => {
      consultas.setQueryData(claveAdmin.pedido(detalle.id), detalle)
      void consultas.invalidateQueries({ queryKey: claveAdmin.todo })
      toast.success(`${codigo} ${MENSAJE[cambio]}`)
    },
    onError: (error) => toast.error(mensajeDeError(error)),
  })
}

/**
 * Confirmar pregunta antes: descuenta el stock y no se deshace (solo cancelando).
 * Si no alcanza el stock, el backend lo rechaza y lo decimos aquí.
 */
export function BotonConfirmar({ pedido, className }: { pedido: PedidoParaAccion; className?: string }) {
  const [abierto, setAbierto] = useState(false)
  const cambiar = useCambiarEstado()
  return (
    <>
      <Button className={cn("h-10", className)} onClick={() => setAbierto(true)}>
        Confirmar
      </Button>
      <AlertDialog open={abierto} onOpenChange={setAbierto}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>¿Confirmar {pedido.codigo}?</AlertDialogTitle>
            <AlertDialogDescription>
              Se descontará el stock. Hazlo cuando el cliente te haya escrito por WhatsApp.
            </AlertDialogDescription>
          </AlertDialogHeader>
          {pedido.stockSuficiente === false && (
            <p role="alert" className="rounded-lg bg-fresa/10 p-3 text-sm font-semibold text-fresa">
              Ya no hay stock suficiente para este pedido: no se podrá confirmar. Cancélalo con el motivo "Sin stock" y
              coordina con el cliente.
            </p>
          )}
          {pedido.uniraHistorial && (
            <p className="rounded-lg bg-arandano/10 p-3 text-sm text-arandano">
              Al confirmar, este pedido unirá el historial de invitado a la cuenta del cliente.
            </p>
          )}
          <AlertDialogFooter>
            <AlertDialogCancel>No</AlertDialogCancel>
            <Button
              disabled={cambiar.isPending}
              onClick={() =>
                cambiar.mutate(
                  { id: pedido.id, codigo: pedido.codigo, cambio: "confirmar" },
                  { onSettled: () => setAbierto(false) },
                )
              }
            >
              {cambiar.isPending ? "Confirmando…" : "Sí, confirmar"}
            </Button>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </>
  )
}

/** "En camino" y "Entregado": un toque, sin diálogo (no tocan el stock). */
export function BotonAvanzar({ pedido, className }: { pedido: PedidoParaAccion; className?: string }) {
  const cambiar = useCambiarEstado()
  const cambio: CambioEstado | null =
    pedido.estado === "CONFIRMADO" ? "en-camino" : pedido.estado === "EN_CAMINO" ? "entregar" : null
  if (!cambio) return null
  return (
    <Button
      className={cn("h-10", className)}
      disabled={cambiar.isPending}
      onClick={() => cambiar.mutate({ id: pedido.id, codigo: pedido.codigo, cambio })}
    >
      {cambio === "en-camino" ? "Salió a entregar" : "Entregado"}
    </Button>
  )
}

/**
 * Cancelar pide el motivo. Si el pedido ya salió (en camino), además si el producto vuelve
 * al stock o se perdió (merma). Desde confirmado el stock siempre vuelve.
 */
export function BotonCancelar({ pedido, className }: { pedido: PedidoParaAccion; className?: string }) {
  const consultas = useQueryClient()
  const [abierto, setAbierto] = useState(false)
  const [motivo, setMotivo] = useState("")
  const [accion, setAccion] = useState<AccionStock>("DEVOLVER")
  const enCamino = pedido.estado === "EN_CAMINO"

  const cancelar = useMutation({
    mutationFn: () => cancelarPedidoAdmin(pedido.id, motivo.trim(), enCamino ? accion : undefined),
    onSuccess: (detalle) => {
      consultas.setQueryData(claveAdmin.pedido(detalle.id), detalle)
      void consultas.invalidateQueries({ queryKey: claveAdmin.todo })
      setAbierto(false)
      toast.success(`${pedido.codigo} cancelado.`)
    },
    onError: (error) => toast.error(mensajeDeError(error)),
  })

  return (
    <>
      <Button
        variant="ghost"
        className={cn("h-10 text-fresa hover:text-fresa", className)}
        onClick={() => setAbierto(true)}
      >
        Cancelar pedido
      </Button>
      <AlertDialog open={abierto} onOpenChange={setAbierto}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Cancelar {pedido.codigo}</AlertDialogTitle>
            <AlertDialogDescription>
              {pedido.estado === "PENDIENTE"
                ? "Todavía no se descontó stock."
                : pedido.estado === "CONFIRMADO"
                  ? "El stock que se descontó vuelve a estar disponible."
                  : "El pedido ya salió. ¿Qué pasa con el producto?"}
            </AlertDialogDescription>
          </AlertDialogHeader>

          <div className="flex flex-col gap-1.5">
            <Label htmlFor="motivo-cancelar">Motivo de cancelación</Label>
            <Textarea
              id="motivo-cancelar"
              value={motivo}
              maxLength={300}
              rows={2}
              placeholder="Por ejemplo: sin stock, el cliente ya no lo quiere…"
              onChange={(e) => setMotivo(e.target.value)}
            />
          </div>

          {enCamino && (
            <fieldset className="flex flex-col gap-2">
              <legend className="mb-1 text-sm font-semibold">El producto</legend>
              {(
                [
                  ["DEVOLVER", "Regresa al stock"],
                  ["MERMA", "Se perdió: registrar como merma"],
                ] as const
              ).map(([valor, texto]) => (
                <label key={valor} className="flex min-h-10 items-center gap-2 rounded-lg border border-borde px-3">
                  <input
                    type="radio"
                    name="accion-stock"
                    value={valor}
                    checked={accion === valor}
                    onChange={() => setAccion(valor)}
                  />
                  {texto}
                </label>
              ))}
            </fieldset>
          )}

          <AlertDialogFooter>
            <AlertDialogCancel>Volver</AlertDialogCancel>
            <Button
              className="bg-fresa text-white hover:bg-fresa/90"
              disabled={!motivo.trim() || cancelar.isPending}
              onClick={() => cancelar.mutate()}
            >
              {cancelar.isPending ? "Cancelando…" : "Confirmar cancelación"}
            </Button>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </>
  )
}

/** Los botones que corresponden al estado del pedido (el backend dice cuáles: `acciones`). */
export function AccionesPedido({ detalle }: { detalle: PedidoDetalleAdmin }) {
  const pedido: PedidoParaAccion = detalle
  return (
    <div className="flex flex-wrap gap-2">
      {detalle.acciones.includes("CONFIRMAR") && <BotonConfirmar pedido={pedido} />}
      {(detalle.acciones.includes("EN_CAMINO") || detalle.acciones.includes("ENTREGAR")) && (
        <BotonAvanzar pedido={pedido} />
      )}
      {detalle.acciones.includes("CANCELAR") && <BotonCancelar pedido={pedido} />}
    </div>
  )
}
