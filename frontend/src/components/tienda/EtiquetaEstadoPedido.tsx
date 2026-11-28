import type { EstadoPedido } from "@/api/tipos"
import { cn } from "@/lib/utils"

const NOMBRE_ESTADO: Record<EstadoPedido, string> = {
  PENDIENTE: "Pendiente",
  CONFIRMADO: "Confirmado",
  EN_CAMINO: "En camino",
  ENTREGADO: "Entregado",
  CANCELADO: "Cancelado",
}

const COLOR_ESTADO: Record<EstadoPedido, string> = {
  PENDIENTE: "bg-mango/20 text-texto",
  CONFIRMADO: "bg-arandano/10 text-arandano",
  EN_CAMINO: "bg-verde-100 text-verde-900",
  ENTREGADO: "bg-verde-700 text-white",
  CANCELADO: "bg-muted text-muted-foreground",
}

export function EtiquetaEstadoPedido({ estado, className }: { estado: EstadoPedido; className?: string }) {
  return (
    <span className={cn("inline-flex rounded-full px-2.5 py-0.5 text-xs font-bold", COLOR_ESTADO[estado], className)}>
      {NOMBRE_ESTADO[estado]}
    </span>
  )
}
