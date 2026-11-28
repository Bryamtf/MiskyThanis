import { zodResolver } from "@hookform/resolvers/zod"
import { useForm } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"

import { cambiarPassword } from "@/api/cuenta"
import { ErrorApi, mensajeDeError } from "@/api/errores"
import { Campo } from "@/components/formulario/Campo"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { contrasenaIngresada, contrasenaNueva, revisarRepetida } from "@/lib/validacion"

const esquema = z.object({ actual: contrasenaIngresada, ...contrasenaNueva }).superRefine(revisarRepetida)
type Datos = z.infer<typeof esquema>

export function SeccionPassword() {
  const { register, handleSubmit, setError, reset, formState } = useForm<Datos>({
    resolver: zodResolver(esquema),
    defaultValues: { actual: "", nueva: "", repetida: "" },
  })

  async function guardar(datos: Datos) {
    try {
      await cambiarPassword(datos.actual, datos.nueva)
      reset()
      toast.success("Cambiamos tu contraseña y cerramos tus otras sesiones.")
    } catch (error) {
      if (error instanceof ErrorApi && error.codigo === "PASSWORD_ACTUAL_INCORRECTA") {
        setError("actual", { type: "server", message: error.message }, { shouldFocus: true })
      } else {
        toast.error(mensajeDeError(error))
      }
    }
  }

  return (
    <section
      aria-labelledby="titulo-password"
      className="flex flex-col gap-4 rounded-2xl border border-borde bg-white p-5"
    >
      <div>
        <h2 id="titulo-password" className="text-2xl font-semibold">
          Cambiar contraseña
        </h2>
        <p className="text-sm text-muted-foreground">Al cambiarla cerramos tus sesiones en otros dispositivos.</p>
      </div>
      <form noValidate onSubmit={handleSubmit(guardar)} className="flex flex-col gap-4">
        <Campo etiqueta="Contraseña actual" requerido error={formState.errors.actual?.message}>
          {(props) => (
            <Input
              {...props}
              {...register("actual")}
              type="password"
              autoComplete="current-password"
              className="h-11 bg-white"
            />
          )}
        </Campo>
        <Campo
          etiqueta="Nueva contraseña"
          requerido
          ayuda="De 8 a 64 caracteres."
          error={formState.errors.nueva?.message}
        >
          {(props) => (
            <Input
              {...props}
              {...register("nueva")}
              type="password"
              autoComplete="new-password"
              className="h-11 bg-white"
            />
          )}
        </Campo>
        <Campo etiqueta="Repite la nueva contraseña" requerido error={formState.errors.repetida?.message}>
          {(props) => (
            <Input
              {...props}
              {...register("repetida")}
              type="password"
              autoComplete="new-password"
              className="h-11 bg-white"
            />
          )}
        </Campo>
        <Button type="submit" className="self-start" disabled={formState.isSubmitting}>
          {formState.isSubmitting ? "Actualizando…" : "Actualizar contraseña"}
        </Button>
      </form>
    </section>
  )
}
