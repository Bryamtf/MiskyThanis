import { useId, type ReactNode } from "react"

import { Label } from "@/components/ui/label"

/** Lo que el campo necesita para quedar unido a su etiqueta, ayuda y error. */
export interface PropsAccesibles {
  id: string
  "aria-invalid": boolean
  "aria-describedby"?: string
}

/**
 * Etiqueta + campo + ayuda + error, enlazados para lectores de pantalla. El campo se
 * pasa como función para recibir el id y los atributos ARIA.
 */
export function Campo({
  etiqueta,
  requerido = false,
  ayuda,
  error,
  children,
}: {
  etiqueta: string
  requerido?: boolean
  ayuda?: string
  error?: string
  children: (props: PropsAccesibles) => ReactNode
}) {
  const id = useId()
  const idAyuda = `${id}-ayuda`
  const idError = `${id}-error`
  const describe = [ayuda ? idAyuda : null, error ? idError : null].filter(Boolean).join(" ") || undefined

  return (
    <div className="flex flex-col gap-1.5">
      <Label htmlFor={id} className="font-semibold">
        {etiqueta}
        {requerido ? (
          <span aria-hidden="true" className="text-fresa">
            {" "}
            *
          </span>
        ) : (
          <span className="font-normal text-muted-foreground"> (opcional)</span>
        )}
      </Label>
      {children({ id, "aria-invalid": Boolean(error), "aria-describedby": describe })}
      {ayuda && !error && (
        <p id={idAyuda} className="text-xs text-muted-foreground">
          {ayuda}
        </p>
      )}
      {error && (
        <p id={idError} role="alert" className="text-sm font-semibold text-fresa">
          {error}
        </p>
      )}
    </div>
  )
}
