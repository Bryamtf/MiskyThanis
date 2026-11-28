import type { ReactNode } from "react"

import { cn } from "@/lib/utils"

/** Título de cada sección del panel, con sus acciones a la derecha. */
export function Encabezado({
  titulo,
  subtitulo,
  acciones,
}: {
  titulo: string
  subtitulo?: string
  acciones?: ReactNode
}) {
  return (
    <div className="flex flex-wrap items-end justify-between gap-3">
      <div>
        <h1 className="text-2xl font-semibold sm:text-3xl">{titulo}</h1>
        {subtitulo && <p className="text-sm text-muted-foreground">{subtitulo}</p>}
      </div>
      {acciones && <div className="flex flex-wrap gap-2">{acciones}</div>}
    </div>
  )
}

export function Tarjeta({
  titulo,
  acciones,
  children,
  className,
}: {
  titulo?: string
  acciones?: ReactNode
  children: ReactNode
  className?: string
}) {
  return (
    <section className={cn("flex flex-col gap-3 rounded-2xl border border-borde bg-white p-4 sm:p-5", className)}>
      {(titulo || acciones) && (
        <div className="flex flex-wrap items-center justify-between gap-2">
          {titulo && <h2 className="text-lg font-semibold">{titulo}</h2>}
          {acciones}
        </div>
      )}
      {children}
    </section>
  )
}

/** Botones tipo píldora para filtrar (estados de pedido, orden de clientes…). */
export function Pildoras<T extends string>({
  opciones,
  valor,
  onCambiar,
  etiqueta,
}: {
  opciones: { valor: T; texto: string }[]
  valor: T
  onCambiar: (valor: T) => void
  etiqueta: string
}) {
  return (
    <div role="group" aria-label={etiqueta} className="-mx-1 flex gap-2 overflow-x-auto px-1 pb-1">
      {opciones.map((opcion) => (
        <button
          key={opcion.valor}
          type="button"
          aria-pressed={opcion.valor === valor}
          onClick={() => onCambiar(opcion.valor)}
          className={cn(
            "min-h-10 shrink-0 rounded-full border px-4 text-sm font-semibold",
            opcion.valor === valor
              ? "border-primary bg-primary text-primary-foreground"
              : "border-borde bg-white text-texto hover:bg-verde-100",
          )}
        >
          {opcion.texto}
        </button>
      ))}
    </div>
  )
}

export function Vacio({ children }: { children: ReactNode }) {
  return <p className="rounded-xl bg-muted/60 p-4 text-center text-sm text-muted-foreground">{children}</p>
}
