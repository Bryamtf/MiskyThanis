import { zodResolver } from "@hookform/resolvers/zod"
import { MailIcon } from "lucide-react"
import { useState } from "react"
import { useForm } from "react-hook-form"
import { Link } from "react-router"
import { z } from "zod"

import { olvidePassword } from "@/api/cuenta"
import { mensajeDeError } from "@/api/errores"
import { CampoTrampa } from "@/components/CampoTrampa"
import { Campo } from "@/components/formulario/Campo"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { useAntispam } from "@/hooks/useAntispam"
import { correo } from "@/lib/validacion"
import { ErrorFormulario, MarcoCuenta } from "@/paginas/cuenta/MarcoCuenta"

const esquema = z.object({ email: correo })
type Datos = z.infer<typeof esquema>

/** Pide el enlace para crear una contraseña nueva. La respuesta es la misma exista o no la cuenta. */
export function OlvidePassword() {
  const antispam = useAntispam(false)
  const [enviadoA, setEnviadoA] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const { register, handleSubmit, formState } = useForm<Datos>({
    resolver: zodResolver(esquema),
    defaultValues: { email: "" },
  })

  async function enviar(datos: Datos) {
    setError(null)
    try {
      await olvidePassword(datos.email, await antispam.encabezados())
      setEnviadoA(datos.email)
    } catch (e) {
      setError(mensajeDeError(e))
    }
  }

  if (enviadoA) {
    return (
      <MarcoCuenta
        titulo="Revisa tu correo"
        subtitulo={
          <>
            Si <strong>{enviadoA}</strong> tiene una cuenta, te llegará un enlace para crear una nueva contraseña. Sirve
            una sola vez y vence en 30 minutos.
          </>
        }
      >
        <MailIcon aria-hidden="true" className="size-12 self-center text-verde-500" />
        <Button asChild variant="secondary" className="h-11">
          <Link to="/ingresar">Volver a iniciar sesión</Link>
        </Button>
      </MarcoCuenta>
    )
  }

  return (
    <MarcoCuenta
      titulo="Recupera tu contraseña"
      subtitulo="Escribe tu correo y te enviaremos un enlace para crear una nueva."
    >
      <form noValidate onSubmit={handleSubmit(enviar)} className="relative flex flex-col gap-4">
        <ErrorFormulario mensaje={error} />
        <Campo etiqueta="Correo" requerido error={formState.errors.email?.message}>
          {(props) => (
            <Input {...props} {...register("email")} type="email" autoComplete="email" className="h-11 bg-white" />
          )}
        </Campo>
        <CampoTrampa {...antispam.campoTrampa} />
        <Button type="submit" className="h-11" disabled={formState.isSubmitting}>
          {formState.isSubmitting ? "Enviando…" : "Enviar enlace"}
        </Button>
      </form>
      <Link to="/ingresar" className="text-center text-sm font-semibold">
        Volver a iniciar sesión
      </Link>
    </MarcoCuenta>
  )
}
