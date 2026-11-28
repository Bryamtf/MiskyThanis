import type { Disponibilidad } from "@/api/tipos"
import { cn } from "@/lib/utils"

/** Nunca se muestra el stock exacto: solo "¡Últimas unidades!" o "Agotado". */
export function EtiquetaDisponibilidad({ valor, className }: { valor: Disponibilidad; className?: string }) {
  if (valor === "DISPONIBLE") return null
  const agotado = valor === "AGOTADO"
  return (
    <span
      className={cn(
        "inline-flex rounded-full px-2.5 py-0.5 text-xs font-bold",
        agotado ? "bg-fresa text-white" : "bg-mango/20 text-texto",
        className,
      )}
    >
      {agotado ? "Agotado" : "¡Últimas unidades!"}
    </span>
  )
}

export function EtiquetaNuevo({ className }: { className?: string }) {
  return (
    <span className={cn("inline-flex rounded-full bg-fresa px-2.5 py-0.5 text-xs font-bold text-white", className)}>
      Nuevo
    </span>
  )
}
