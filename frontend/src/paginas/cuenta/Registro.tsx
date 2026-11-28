import { zodResolver } from "@hookform/resolvers/zod"
import { MailCheckIcon } from "lucide-react"
import { useState } from "react"
import { useForm } from "react-hook-form"
import { Link, useSearchParams } from "react-router"
import { z } from "zod"

import { reenviarVerificacion, registrarse } from "@/api/cuenta"
import { ErrorApi, mensajeDeError } from "@/api/errores"
import { CampoTrampa } from "@/components/CampoTrampa"
import { Campo } from "@/components/formulario/Campo"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { useAntispam } from "@/hooks/useAntispam"
import { aplicarErroresDelServidor, celular, contrasena, correo, nombre } from "@/lib/validacion"
import { destinoSeguro, enlaceIngresar } from "@/lib/volver"
import { ErrorFormulario, MarcoCuenta } from "@/paginas/cuenta/MarcoCuenta"

const esquema = z.object({ nombre, telefono: celular, email: correo, password: contrasena })
type Entrada = z.input<typeof esquema>
type Salida = z.output<typeof esquema>

/** Crear cuenta. Al terminar la sesión ya está abierta; falta confirmar el correo. */
export function Registro() {
  const [parametros] = useSearchParams()
  const volver = parametros.get("volver")
  const antispam = useAntispam()
  const [error, setErrorGeneral] = useState<string | null>(null)
  const [creada, setCreada] = useState<string | null>(null)
  const { register, handleSubmit, setError, formState } = useForm<Entrada, unknown, Salida>({
    resolver: zodResolver(esquema),
    defaultValues: { nombre: "", telefono: "", email: "", password: "" },
  })

  async function enviar(datos: Salida) {
    setErrorGeneral(null)
    try {
      const sesion = await registrarse(datos, await antispam.encabezados())
      setCreada(sesion.usuario.email)
    } catch (e) {
      if (e instanceof ErrorApi && e.codigo === "EMAIL_YA_REGISTRADO") {
        setError("email", { type: "server", message: e.message }, { shouldFocus: true })
      } else if (e instanceof ErrorApi && e.codigo === "TELEFONO_YA_REGISTRADO") {
        setError("telefono", { type: "server", message: e.message }, { shouldFocus: true })
      } else if (!aplicarErroresDelServidor(e, setError)) {
        setErrorGeneral(mensajeDeError(e))
      }
    }
  }

  if (creada) return <RevisaTuCorreo email={creada} destino={destinoSeguro(volver)} />

  return (
    <MarcoCuenta titulo="Crea tu cuenta" subtitulo="Guarda tu dirección y revisa tus pedidos cuando quieras.">
      <form noValidate onSubmit={handleSubmit(enviar)} className="relative flex flex-col gap-4">
        <ErrorFormulario mensaje={error} />
        <Campo etiqueta="Nombre" requerido error={formState.errors.nombre?.message}>
          {(props) => <Input {...props} {...register("nombre")} autoComplete="name" className="h-11 bg-white" />}
        </Campo>
        <Campo
          etiqueta="Celular (WhatsApp)"
          requerido
          ayuda="Con él te reconocemos cuando pides por WhatsApp."
          error={formState.errors.telefono?.message}
        >
          {(props) => (
            <div className="flex">
              <span className="flex items-center rounded-l-md border border-r-0 border-input bg-muted px-3 text-sm">
                +51
              </span>
              <Input
                {...props}
                {...register("telefono")}
                type="tel"
                inputMode="tel"
                autoComplete="tel-national"
                placeholder="987 654 321"
                className="h-11 rounded-l-none bg-white"
              />
            </div>
          )}
        </Campo>
        <Campo etiqueta="Correo" requerido error={formState.errors.email?.message}>
          {(props) => (
            <Input {...props} {...register("email")} type="email" autoComplete="email" className="h-11 bg-white" />
          )}
        </Campo>
        <Campo etiqueta="Contraseña" requerido ayuda="De 8 a 64 caracteres." error={formState.errors.password?.message}>
          {(props) => (
            <Input
              {...props}
              {...register("password")}
              type="password"
              autoComplete="new-password"
              className="h-11 bg-white"
            />
          )}
        </Campo>
        <CampoTrampa {...antispam.campoTrampa} />
        <Button type="submit" className="h-11" disabled={formState.isSubmitting}>
          {formState.isSubmitting ? "Creando tu cuenta…" : "Crear cuenta"}
        </Button>
      </form>
      <p className="text-center text-sm text-muted-foreground">
        ¿Ya tienes cuenta? <Link to={enlaceIngresar(volver ?? undefined)}>Inicia sesión</Link>
      </p>
    </MarcoCuenta>
  )
}

function RevisaTuCorreo({ email, destino }: { email: string; destino: string }) {
  const [reenviado, setReenviado] = useState(false)
  return (
    <MarcoCuenta
      titulo="Revisa tu correo"
      subtitulo={
        <>
          Te enviamos un enlace a <strong>{email}</strong> para confirmar tu correo. Mientras tanto, ya puedes pedir.
        </>
      }
    >
      <MailCheckIcon aria-hidden="true" className="size-12 self-center text-verde-500" />
      <Button asChild className="h-11">
        <Link to={destino} replace>
          {destino === "/cuenta" ? "Ir a mi cuenta" : "Continuar"}
        </Link>
      </Button>
      <Button
        variant="ghost"
        disabled={reenviado}
        onClick={() => {
          setReenviado(true)
          void reenviarVerificacion(email).catch(() => setReenviado(false))
        }}
      >
        {reenviado ? "Te lo volvimos a enviar" : "Reenviar correo"}
      </Button>
    </MarcoCuenta>
  )
}
