import { CheckIcon } from "lucide-react"

import type { SeguimientoVista } from "@/api/tipos"
import { pasosDelPedido } from "@/paginas/tienda/seguimiento/pasos"
import { fechaHora } from "@/lib/formato"
import { cn } from "@/lib/utils"

export function PasosSeguimiento({ pedido }: { pedido: SeguimientoVista }) {
  return (
    <ol className="flex flex-col">
      {pasosDelPedido(pedido).map((paso, i, todos) => (
        <li key={paso.titulo} className="flex gap-3" aria-current={paso.estado === "actual" ? "step" : undefined}>
          <div className="flex flex-col items-center">
            <span
              className={cn(
                "flex size-8 shrink-0 items-center justify-center rounded-full border-2 text-sm font-bold",
                paso.estado === "hecho" && "border-primary bg-primary text-primary-foreground",
                paso.estado === "actual" && "border-primary bg-white text-primary",
                paso.estado === "pendiente" && "border-borde bg-white text-muted-foreground",
              )}
            >
              {paso.estado === "hecho" ? <CheckIcon aria-hidden="true" className="size-4" /> : i + 1}
            </span>
            {i < todos.length - 1 && (
              <span
                aria-hidden="true"
                className={cn("w-0.5 flex-1", paso.estado === "hecho" ? "bg-primary" : "bg-borde")}
              />
            )}
          </div>
          <div className="pb-5">
            <p className={cn("font-bold", paso.estado === "pendiente" ? "text-muted-foreground" : "text-verde-900")}>
              {paso.titulo}
            </p>
            <p className="text-sm text-muted-foreground">{paso.ayuda}</p>
            {paso.fecha && paso.estado !== "pendiente" && (
              <p className="text-xs text-muted-foreground">{fechaHora(paso.fecha)}</p>
            )}
          </div>
        </li>
      ))}
    </ol>
  )
}
