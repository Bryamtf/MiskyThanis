import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { useState } from "react"
import { toast } from "sonner"

import { claveAdmin, consultaMovimientos, registrarMovimiento } from "@/api/admin"
import { mensajeDeError } from "@/api/errores"
import type { MovimientoVista, StockVariante } from "@/api/tipos"
import { Button } from "@/components/ui/button"
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { fechaHora } from "@/lib/formato"
import { conSigno, diferenciaContada } from "@/paginas/admin/stock/ajustes"

type Tipo = "ENTRADA" | "MERMA" | "AJUSTE"

const TIPOS: { valor: Tipo; texto: string; ayuda: string; etiquetaCantidad: string }[] = [
  {
    valor: "ENTRADA",
    texto: "Entrada",
    ayuda: "Llegó producción o mercadería.",
    etiquetaCantidad: "Cantidad que entra",
  },
  { valor: "MERMA", texto: "Merma", ayuda: "Se venció, se rompió o se derramó.", etiquetaCantidad: "Cantidad perdida" },
  {
    valor: "AJUSTE",
    texto: "Conteo",
    ayuda: "Contaste y el número no coincide.",
    etiquetaCantidad: "Stock real contado",
  },
]

const NOMBRE_MOVIMIENTO: Record<MovimientoVista["tipo"], string> = {
  ENTRADA: "Entrada",
  SALIDA_PEDIDO: "Salida por pedido",
  DEVOLUCION: "Devolución",
  AJUSTE: "Ajuste",
  MERMA: "Merma",
}

/** Registrar una entrada, una merma o un conteo, con nota, y ver los últimos movimientos. */
export function DialogoMovimiento({ variante, onCerrar }: { variante: StockVariante; onCerrar: () => void }) {
  const consultas = useQueryClient()
  const movimientos = useQuery(consultaMovimientos(variante.varianteId))
  const [tipo, setTipo] = useState<Tipo>("ENTRADA")
  const [cantidad, setCantidad] = useState("")
  const [nota, setNota] = useState("")
  const elegido = TIPOS.find((t) => t.valor === tipo)!

  const numero = Number(cantidad)
  const valido = cantidad !== "" && Number.isInteger(numero) && (tipo === "AJUSTE" ? numero >= 0 : numero > 0)
  const enviar = tipo === "AJUSTE" ? diferenciaContada(variante.stock, numero) : numero
  const resultado = tipo === "ENTRADA" ? variante.stock + numero : tipo === "MERMA" ? variante.stock - numero : numero
  const error = !valido
    ? null
    : tipo === "MERMA" && numero > variante.stock
      ? `Solo hay ${variante.stock}.`
      : tipo === "AJUSTE" && enviar === 0
        ? "El conteo coincide con el stock: no hay nada que ajustar."
        : null

  const registrar = useMutation({
    mutationFn: () => registrarMovimiento(variante.varianteId, tipo, enviar, nota.trim()),
    onSuccess: (movimiento) => {
      void consultas.invalidateQueries({ queryKey: claveAdmin.todo })
      toast.success(`${NOMBRE_MOVIMIENTO[movimiento.tipo]} registrada. Quedan ${movimiento.stockResultante}.`)
      onCerrar()
    },
    onError: (e) => toast.error(mensajeDeError(e)),
  })

  return (
    <Dialog open onOpenChange={(abierto) => !abierto && onCerrar()}>
      <DialogContent className="max-h-[90dvh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{[variante.producto, variante.variante].filter(Boolean).join(" · ")}</DialogTitle>
          <DialogDescription>
            Stock actual: <strong>{variante.stock}</strong> · mínimo {variante.stockMinimo}
          </DialogDescription>
        </DialogHeader>

        <form
          className="flex flex-col gap-4"
          onSubmit={(e) => {
            e.preventDefault()
            if (valido && !error) registrar.mutate()
          }}
        >
          <fieldset className="grid grid-cols-3 gap-2">
            <legend className="mb-2 text-sm font-semibold">Movimiento</legend>
            {TIPOS.map((t) => (
              <label
                key={t.valor}
                className="flex min-h-11 cursor-pointer items-center justify-center rounded-lg border border-borde px-2 text-sm font-semibold has-checked:border-primary has-checked:bg-primary has-checked:text-primary-foreground"
              >
                <input
                  type="radio"
                  name="tipo-movimiento"
                  className="sr-only"
                  checked={tipo === t.valor}
                  onChange={() => setTipo(t.valor)}
                />
                {t.texto}
              </label>
            ))}
          </fieldset>
          <p className="-mt-2 text-xs text-muted-foreground">{elegido.ayuda}</p>

          <div className="flex flex-col gap-1.5">
            <Label htmlFor="cantidad-movimiento">{elegido.etiquetaCantidad}</Label>
            <Input
              id="cantidad-movimiento"
              type="number"
              inputMode="numeric"
              min={0}
              step={1}
              value={cantidad}
              onChange={(e) => setCantidad(e.target.value)}
              className="h-11 bg-white"
              aria-describedby="vista-previa-movimiento"
            />
            <p
              id="vista-previa-movimiento"
              className={error ? "text-sm font-semibold text-fresa" : "text-sm text-muted-foreground"}
            >
              {error ?? (valido ? `Quedarán ${resultado}${tipo === "AJUSTE" ? ` (${conSigno(enviar)})` : ""}.` : " ")}
            </p>
          </div>

          <div className="flex flex-col gap-1.5">
            <Label htmlFor="nota-movimiento">Nota (opcional)</Label>
            <Input
              id="nota-movimiento"
              value={nota}
              maxLength={300}
              placeholder={tipo === "MERMA" ? "Por ejemplo: envase dañado" : "Por ejemplo: producción del día"}
              onChange={(e) => setNota(e.target.value)}
              className="h-11 bg-white"
            />
          </div>

          <DialogFooter>
            <Button type="button" variant="ghost" onClick={onCerrar}>
              Cerrar
            </Button>
            <Button type="submit" disabled={!valido || Boolean(error) || registrar.isPending}>
              {registrar.isPending ? "Guardando…" : "Guardar movimiento"}
            </Button>
          </DialogFooter>
        </form>

        <div className="border-t border-borde pt-3">
          <h3 className="mb-2 text-sm font-semibold">Últimos movimientos</h3>
          {movimientos.data?.contenido.length ? (
            <ul className="flex flex-col gap-1.5 text-sm">
              {movimientos.data.contenido.map((m) => (
                <li key={m.id} className="flex justify-between gap-3">
                  <span>
                    {NOMBRE_MOVIMIENTO[m.tipo]}
                    <span className="block text-xs text-muted-foreground">
                      {fechaHora(m.creadoEn)}
                      {m.nota ? ` · ${m.nota}` : ""}
                    </span>
                  </span>
                  <span className="text-right tabular-nums">
                    <span className={m.cantidad < 0 ? "font-semibold text-fresa" : "font-semibold text-verde-700"}>
                      {conSigno(m.cantidad)}
                    </span>
                    <span className="block text-xs text-muted-foreground">quedó en {m.stockResultante}</span>
                  </span>
                </li>
              ))}
            </ul>
          ) : (
            <p className="text-sm text-muted-foreground">
              {movimientos.isPending ? "Cargando…" : "Sin movimientos todavía."}
            </p>
          )}
        </div>
      </DialogContent>
    </Dialog>
  )
}
