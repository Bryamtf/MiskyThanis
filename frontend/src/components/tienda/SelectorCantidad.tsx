import { MinusIcon, PlusIcon } from "lucide-react"

import { Button } from "@/components/ui/button"
import { MAX_UNIDADES } from "@/estado/carrito"
import { cn } from "@/lib/utils"

/** − 2 + con botones de 44 px (cómodos en el celular). */
export function SelectorCantidad({
  valor,
  onCambiar,
  minimo = 1,
  maximo = MAX_UNIDADES,
  etiqueta,
  className,
}: {
  valor: number
  onCambiar: (cantidad: number) => void
  /** 0 permite bajar hasta quitar la línea. */
  minimo?: number
  maximo?: number
  /** Para lectores de pantalla, por ejemplo "Yogurt de fresa 1 L". */
  etiqueta: string
  className?: string
}) {
  return (
    <div className={cn("inline-flex items-center gap-1 rounded-full border border-borde bg-white p-0.5", className)}>
      <Button
        type="button"
        variant="ghost"
        size="icon"
        className="size-10 rounded-full"
        aria-label={minimo === 0 && valor === 1 ? `Quitar ${etiqueta}` : `Una menos de ${etiqueta}`}
        disabled={valor <= minimo}
        onClick={() => onCambiar(valor - 1)}
      >
        <MinusIcon aria-hidden="true" />
      </Button>
      <span className="min-w-6 text-center font-semibold tabular-nums" aria-live="polite">
        {valor}
      </span>
      <Button
        type="button"
        variant="ghost"
        size="icon"
        className="size-10 rounded-full"
        aria-label={`Una más de ${etiqueta}`}
        disabled={valor >= maximo}
        onClick={() => onCambiar(valor + 1)}
      >
        <PlusIcon aria-hidden="true" />
      </Button>
    </div>
  )
}
