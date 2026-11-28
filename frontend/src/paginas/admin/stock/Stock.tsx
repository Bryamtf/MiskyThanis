import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { MinusIcon, PlusIcon, SearchIcon } from "lucide-react"
import { useState } from "react"
import { toast } from "sonner"

import { claveAdmin, consultaStock, registrarMovimiento } from "@/api/admin"
import { mensajeDeError } from "@/api/errores"
import type { StockVariante } from "@/api/tipos"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Skeleton } from "@/components/ui/skeleton"
import { useRetrasado } from "@/hooks/useRetrasado"
import { cn } from "@/lib/utils"
import { Encabezado, Vacio } from "@/paginas/admin/componentes"
import {
  aplicarToque,
  conSigno,
  estadoStock,
  sinPendiente,
  type EstadoStock,
  type Pendientes,
} from "@/paginas/admin/stock/ajustes"
import { DialogoMovimiento } from "@/paginas/admin/stock/DialogoMovimiento"

const ETIQUETA: Record<EstadoStock, { texto: string; clase: string }> = {
  OK: { texto: "OK", clase: "bg-verde-100 text-verde-900" },
  BAJO: { texto: "Bajo", clase: "bg-mango/20 text-texto" },
  AGOTADO: { texto: "Agotado", clase: "bg-fresa text-white" },
}

/** El stock solo cambia registrando movimientos: entradas, mermas y ajustes. */
export function Stock() {
  const consultas = useQueryClient()
  const [q, setQ] = useState("")
  const qRetrasado = useRetrasado(q)
  const stock = useQuery(consultaStock(qRetrasado.trim()))
  const [pendientes, setPendientes] = useState<Pendientes>({})
  const [abierta, setAbierta] = useState<StockVariante | null>(null)

  const guardar = useMutation({
    mutationFn: ({ variante, diferencia }: { variante: StockVariante; diferencia: number }) =>
      registrarMovimiento(variante.varianteId, "AJUSTE", diferencia, "Ajuste rápido desde el panel"),
    onSuccess: (movimiento, { variante }) => {
      setPendientes((p) => sinPendiente(p, variante.varianteId))
      void consultas.invalidateQueries({ queryKey: claveAdmin.todo })
      toast.success(`${variante.producto}: quedan ${movimiento.stockResultante}.`)
    },
    onError: (error) => toast.error(mensajeDeError(error)),
  })

  return (
    <div className="flex flex-col gap-4">
      <Encabezado
        titulo="Stock"
        subtitulo="Toca − o + y guarda, o abre una variante para registrar una entrada, una merma o un conteo."
      />
      <label className="relative">
        <span className="sr-only">Buscar variante</span>
        <SearchIcon
          aria-hidden="true"
          className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground"
        />
        <Input
          type="search"
          value={q}
          placeholder="Producto, sabor o SKU"
          onChange={(e) => setQ(e.target.value)}
          className="h-10 bg-white pl-9"
        />
      </label>

      {stock.isPending ? (
        <Skeleton className="h-64 rounded-2xl" />
      ) : stock.isError ? (
        <Vacio>{mensajeDeError(stock.error)}</Vacio>
      ) : stock.data.length === 0 ? (
        <Vacio>{q ? "No hay variantes con esa búsqueda." : "Todavía no hay variantes. Créalas en Productos."}</Vacio>
      ) : (
        <ul className="flex flex-col gap-2">
          {stock.data.map((v) => {
            const pendiente = pendientes[v.varianteId] ?? 0
            const estado = estadoStock(v.stock + pendiente, v.stockMinimo)
            const nombre = [v.producto, v.variante].filter(Boolean).join(" · ")
            return (
              <li
                key={v.varianteId}
                className="flex flex-wrap items-center gap-3 rounded-2xl border border-borde bg-white p-3"
              >
                <button
                  type="button"
                  onClick={() => setAbierta(v)}
                  className="min-w-0 flex-1 text-left"
                  aria-label={`Registrar movimiento de ${nombre}`}
                >
                  <p className="truncate font-semibold text-verde-900">{nombre}</p>
                  <p className="text-xs text-muted-foreground">
                    {v.sku} · mín. {v.stockMinimo}
                    {!v.vendible && " · no visible en la tienda"}
                  </p>
                </button>

                <span className={cn("rounded-full px-2.5 py-0.5 text-xs font-bold", ETIQUETA[estado].clase)}>
                  {ETIQUETA[estado].texto}
                </span>

                <div className="flex items-center gap-1">
                  <Button
                    variant="outline"
                    size="icon"
                    className="size-10 rounded-full"
                    aria-label={`Una menos de ${nombre}`}
                    disabled={v.stock + pendiente <= 0}
                    onClick={() => setPendientes((p) => aplicarToque(p, v.varianteId, -1, v.stock))}
                  >
                    <MinusIcon aria-hidden="true" />
                  </Button>
                  <span className="min-w-14 text-center font-bold tabular-nums" aria-live="polite">
                    {v.stock + pendiente}
                    {pendiente !== 0 && (
                      <span className="block text-xs font-semibold text-arandano">{conSigno(pendiente)}</span>
                    )}
                  </span>
                  <Button
                    variant="outline"
                    size="icon"
                    className="size-10 rounded-full"
                    aria-label={`Una más de ${nombre}`}
                    onClick={() => setPendientes((p) => aplicarToque(p, v.varianteId, 1, v.stock))}
                  >
                    <PlusIcon aria-hidden="true" />
                  </Button>
                </div>

                {pendiente !== 0 && (
                  <div className="flex w-full justify-end gap-2 sm:w-auto">
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => setPendientes((p) => sinPendiente(p, v.varianteId))}
                    >
                      Descartar
                    </Button>
                    <Button
                      size="sm"
                      disabled={guardar.isPending}
                      onClick={() => guardar.mutate({ variante: v, diferencia: pendiente })}
                    >
                      Guardar {conSigno(pendiente)}
                    </Button>
                  </div>
                )}
              </li>
            )
          })}
        </ul>
      )}

      {abierta && <DialogoMovimiento variante={abierta} onCerrar={() => setAbierta(null)} />}
    </div>
  )
}
