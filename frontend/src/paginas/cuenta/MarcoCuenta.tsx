import type { ReactNode } from "react"

/** Tarjeta centrada para login, registro y los enlaces del correo. */
export function MarcoCuenta({
  titulo,
  subtitulo,
  children,
}: {
  titulo: string
  subtitulo?: ReactNode
  children: ReactNode
}) {
  return (
    <section className="mx-auto flex w-full max-w-md flex-col gap-5 rounded-3xl border border-borde bg-white p-6 sm:p-8">
      <div className="flex flex-col gap-1">
        <h1 className="text-3xl font-semibold">{titulo}</h1>
        {subtitulo && <p className="text-muted-foreground">{subtitulo}</p>}
      </div>
      {children}
    </section>
  )
}

/** Error general de un formulario (lo que no es de un campo). */
export function ErrorFormulario({ mensaje }: { mensaje: string | null }) {
  if (!mensaje) return null
  return (
    <p role="alert" className="rounded-lg bg-fresa/10 p-3 text-sm font-semibold text-fresa">
      {mensaje}
    </p>
  )
}
