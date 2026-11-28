import { zodResolver } from "@hookform/resolvers/zod"
import { useState } from "react"
import { useForm } from "react-hook-form"
import { useNavigate } from "react-router"
import { z } from "zod"

import { mensajeDeError } from "@/api/errores"
import { consultarPedido } from "@/api/pedidos"
import { CampoTrampa } from "@/components/CampoTrampa"
import { Campo } from "@/components/formulario/Campo"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { useAntispam } from "@/hooks/useAntispam"
import { celular } from "@/lib/validacion"

const esquema = z.object({
  codigo: z
    .string()
    .trim()
    .min(1, "Escribe el código de tu pedido")
    .transform((texto) => texto.toUpperCase())
    .pipe(z.string().regex(/^YG-\d{6,}$/, "El código tiene la forma YG-000042")),
  telefono: celular,
})

type Entrada = z.input<typeof esquema>
type Salida = z.output<typeof esquema>

/** Respaldo del enlace de seguimiento: código + celular del pedido. */
export function ConsultarPedido() {
  const navegar = useNavigate()
  const antispam = useAntispam()
  const [error, setError] = useState<string | null>(null)
  const { register, handleSubmit, formState } = useForm<Entrada, unknown, Salida>({
    resolver: zodResolver(esquema),
    defaultValues: { codigo: "", telefono: "" },
  })

  async function enviar(datos: Salida) {
    setError(null)
    try {
      const respuesta = await consultarPedido(datos.codigo, datos.telefono, await antispam.encabezados())
      navegar(`/seguimiento/${respuesta.tokenSeguimiento}`)
    } catch (e) {
      setError(mensajeDeError(e))
    }
  }

  return (
    <section className="mx-auto flex max-w-md flex-col gap-5">
      <div>
        <h1 className="text-3xl font-semibold">Seguir mi pedido</h1>
        <p className="text-muted-foreground">¿No tienes el enlace? Consulta con tu código y tu celular.</p>
      </div>
      <form noValidate onSubmit={handleSubmit(enviar)} className="relative flex flex-col gap-4">
        {error && (
          <p role="alert" className="rounded-lg bg-fresa/10 p-3 text-sm font-semibold text-fresa">
            {error}
          </p>
        )}
        <Campo etiqueta="Código del pedido" requerido error={formState.errors.codigo?.message}>
          {(props) => (
            <Input
              {...props}
              {...register("codigo")}
              placeholder="YG-000042"
              autoCapitalize="characters"
              className="h-11 bg-white uppercase"
            />
          )}
        </Campo>
        <Campo etiqueta="Celular" requerido error={formState.errors.telefono?.message}>
          {(props) => (
            <Input
              {...props}
              {...register("telefono")}
              type="tel"
              inputMode="tel"
              autoComplete="tel-national"
              placeholder="987 654 321"
              className="h-11 bg-white"
            />
          )}
        </Campo>
        <CampoTrampa {...antispam.campoTrampa} />
        <Button type="submit" className="h-11" disabled={formState.isSubmitting}>
          {formState.isSubmitting ? "Buscando…" : "Consultar"}
        </Button>
      </form>
    </section>
  )
}
