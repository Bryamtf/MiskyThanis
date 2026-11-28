import { zodResolver } from "@hookform/resolvers/zod"
import { CheckCircle2Icon } from "lucide-react"
import { useState } from "react"
import { useForm } from "react-hook-form"
import { Link, useSearchParams } from "react-router"
import { z } from "zod"

import { restablecerPassword } from "@/api/cuenta"
import { ErrorApi, mensajeDeError } from "@/api/errores"
import { Campo } from "@/components/formulario/Campo"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { contrasenaNueva, revisarRepetida } from "@/lib/validacion"
import { ErrorFormulario, MarcoCuenta } from "@/paginas/cuenta/MarcoCuenta"

const esquema = z.object(contrasenaNueva).superRefine(revisarRepetida)
type Datos = z.infer<typeof esquema>

/** Enlace del correo de "olvidé mi contraseña": /restablecer-password?token=… */
export function RestablecerPassword() {
  const [parametros] = useSearchParams()
  const token = parametros.get("token") ?? ""
  const [listo, setListo] = useState(false)
  const [enlaceVencido, setEnlaceVencido] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const { register, handleSubmit, formState } = useForm<Datos>({
    resolver: zodResolver(esquema),
    defaultValues: { nueva: "", repetida: "" },
  })

  async function enviar(datos: Datos) {
    setError(null)
    try {
      await restablecerPassword(token, datos.nueva)
      setListo(true)
    } catch (e) {
      if (e instanceof ErrorApi && e.codigo === "TOKEN_INVALIDO") setEnlaceVencido(true)
      else setError(mensajeDeError(e))
    }
  }

  if (!token || enlaceVencido) return <EnlaceInvalido />
  if (listo) {
    return (
      <MarcoCuenta
        titulo="Contraseña actualizada"
        subtitulo="Por seguridad cerramos tus sesiones abiertas. Entra con tu nueva contraseña."
      >
        <CheckCircle2Icon aria-hidden="true" className="size-12 self-center text-verde-500" />
        <Button asChild className="h-11">
          <Link to="/ingresar" replace>
            Iniciar sesión
          </Link>
        </Button>
      </MarcoCuenta>
    )
  }

  return (
    <MarcoCuenta titulo="Crea una nueva contraseña" subtitulo="Usa al menos 8 caracteres.">
      <form noValidate onSubmit={handleSubmit(enviar)} className="flex flex-col gap-4">
        <ErrorFormulario mensaje={error} />
        <Campo etiqueta="Nueva contraseña" requerido error={formState.errors.nueva?.message}>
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
        <Campo etiqueta="Repite la contraseña" requerido error={formState.errors.repetida?.message}>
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
        <Button type="submit" className="h-11" disabled={formState.isSubmitting}>
          {formState.isSubmitting ? "Guardando…" : "Guardar contraseña"}
        </Button>
      </form>
    </MarcoCuenta>
  )
}

function EnlaceInvalido() {
  return (
    <MarcoCuenta
      titulo="El enlace ya no sirve"
      subtitulo="Venció o ya se usó. Pide uno nuevo: sirve una vez y dura 30 minutos."
    >
      <Button asChild className="h-11">
        <Link to="/olvide-password">Pedir un enlace nuevo</Link>
      </Button>
    </MarcoCuenta>
  )
}
