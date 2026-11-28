import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { toast } from "sonner"

import { claveAdmin, consultaAjustes, guardarAjustes } from "@/api/admin"
import { claves } from "@/app/consultas"
import { mensajeDeError } from "@/api/errores"
import type { ModoTienda } from "@/api/tipos"
import { cn } from "@/lib/utils"

const MODOS: { valor: ModoTienda; texto: string; ayuda: string }[] = [
  { valor: "AUTOMATICO", texto: "Según horario", ayuda: "Abre y cierra sola con el horario" },
  { valor: "ABIERTA", texto: "Abierta", ayuda: "Recibe pedidos aunque esté fuera de horario" },
  { valor: "CERRADA", texto: "Cerrada", ayuda: "Se puede ver el catálogo pero no pedir" },
]

/**
 * Abrir o cerrar la tienda al instante (a mano en el inicio, como en el prototipo). El
 * modo manual manda sobre el horario hasta volver a "Según horario".
 */
export function InterruptorTienda({ compacto = false }: { compacto?: boolean }) {
  const consultas = useQueryClient()
  const ajustes = useQuery(consultaAjustes)
  const cambiar = useMutation({
    mutationFn: (modo: ModoTienda) => guardarAjustes({ ...ajustes.data!, modoTienda: modo }),
    onSuccess: (guardados) => {
      consultas.setQueryData(consultaAjustes.queryKey, guardados)
      void consultas.invalidateQueries({ queryKey: claves.estadoTienda })
      void consultas.invalidateQueries({ queryKey: claveAdmin.dashboard })
      toast.success(`Tienda: ${MODOS.find((m) => m.valor === guardados.modoTienda)?.texto.toLowerCase()}.`)
    },
    onError: (error) => {
      const sinWhatsapp = !ajustes.data?.whatsappTienda
      toast.error(sinWhatsapp ? "Primero configura el WhatsApp de la tienda en Configuración." : mensajeDeError(error))
    },
  })

  if (!ajustes.data) return null
  const actual = cambiar.isPending ? cambiar.variables : ajustes.data.modoTienda
  return (
    <div
      role="radiogroup"
      aria-label="Estado de la tienda"
      className={cn("flex gap-1 rounded-full bg-muted p-1", compacto && "text-xs")}
    >
      {MODOS.map((modo) => (
        <button
          key={modo.valor}
          type="button"
          role="radio"
          aria-checked={actual === modo.valor}
          title={modo.ayuda}
          disabled={cambiar.isPending}
          onClick={() => actual !== modo.valor && cambiar.mutate(modo.valor)}
          className={cn(
            "min-h-9 flex-1 rounded-full px-3 font-semibold whitespace-nowrap",
            actual === modo.valor
              ? modo.valor === "CERRADA"
                ? "bg-fresa text-white"
                : "bg-primary text-primary-foreground"
              : "text-texto hover:bg-white",
          )}
        >
          {modo.texto}
        </button>
      ))}
    </div>
  )
}
