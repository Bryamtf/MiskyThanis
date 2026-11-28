import { zodResolver } from "@hookform/resolvers/zod"
import { useQuery, useQueryClient } from "@tanstack/react-query"
import { useForm } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"

import { guardarDireccion } from "@/api/cuenta"
import { ErrorApi, mensajeDeError } from "@/api/errores"
import { consultaContactoCuenta } from "@/api/pedidos"
import { consultaDistritos } from "@/api/tienda"
import { Campo } from "@/components/formulario/Campo"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Skeleton } from "@/components/ui/skeleton"
import { aplicarErroresDelServidor } from "@/lib/validacion"

const esquema = z.object({
  distritoId: z.string().min(1, "Elige tu distrito"),
  direccion: z.string().trim().max(200, "La dirección admite hasta 200 caracteres"),
  referencia: z.string().trim().max(200, "La referencia admite hasta 200 caracteres"),
})
type Datos = z.infer<typeof esquema>

/** La dirección con la que se precarga el checkout. */
export function SeccionDireccion() {
  const consultas = useQueryClient()
  const contacto = useQuery(consultaContactoCuenta)
  const distritos = useQuery(consultaDistritos)
  const datos = contacto.data
  const { register, handleSubmit, setError, formState } = useForm<Datos>({
    resolver: zodResolver(esquema),
    values: {
      distritoId: datos?.distritoId ? String(datos.distritoId) : "",
      direccion: datos?.direccion ?? "",
      referencia: datos?.referencia ?? "",
    },
  })

  async function guardar(valores: Datos) {
    try {
      const actualizado = await guardarDireccion({
        distritoId: Number(valores.distritoId),
        direccion: valores.direccion || undefined,
        referencia: valores.referencia || undefined,
      })
      consultas.setQueryData(consultaContactoCuenta.queryKey, actualizado)
      toast.success("Guardamos tu dirección.")
    } catch (error) {
      if (error instanceof ErrorApi && error.codigo === "CLIENTE_NO_ENLAZADO") {
        toast.info(error.message)
      } else if (!aplicarErroresDelServidor(error, setError)) {
        toast.error(mensajeDeError(error))
      }
    }
  }

  return (
    <section
      aria-labelledby="titulo-direccion"
      className="flex flex-col gap-4 rounded-2xl border border-borde bg-white p-5"
    >
      <div>
        <h2 id="titulo-direccion" className="text-2xl font-semibold">
          Dirección guardada
        </h2>
        <p className="text-sm text-muted-foreground">La usamos para llenar tu próximo pedido automáticamente.</p>
      </div>

      {contacto.isPending ? (
        <Skeleton className="h-40" />
      ) : datos?.unionPendiente || !datos?.telefono ? (
        // La cuenta usa el celular de compras anteriores como invitado: hasta que confirmemos
        // un pedido hecho con la sesión, esos datos todavía no son de esta cuenta.
        <p className="rounded-lg bg-verde-100 p-3 text-sm text-verde-900">
          Podrás guardar tu dirección cuando confirmemos tu primer pedido.
        </p>
      ) : (
        <form noValidate onSubmit={handleSubmit(guardar)} className="flex flex-col gap-4">
          <Campo etiqueta="Distrito" requerido error={formState.errors.distritoId?.message}>
            {(props) => (
              <select
                {...props}
                {...register("distritoId")}
                className="h-11 w-full rounded-md border border-input bg-white px-3 text-base"
              >
                <option value="">Elige tu distrito</option>
                {distritos.data?.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.nombre}
                  </option>
                ))}
              </select>
            )}
          </Campo>
          <Campo etiqueta="Dirección" error={formState.errors.direccion?.message}>
            {(props) => (
              <Input {...props} {...register("direccion")} autoComplete="street-address" className="h-11 bg-white" />
            )}
          </Campo>
          <Campo etiqueta="Referencia" error={formState.errors.referencia?.message}>
            {(props) => <Input {...props} {...register("referencia")} className="h-11 bg-white" />}
          </Campo>
          <Button type="submit" className="self-start" disabled={!formState.isDirty || formState.isSubmitting}>
            {formState.isSubmitting ? "Guardando…" : "Guardar dirección"}
          </Button>
        </form>
      )}
    </section>
  )
}
