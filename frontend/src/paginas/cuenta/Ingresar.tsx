import { zodResolver } from "@hookform/resolvers/zod"
import { useState } from "react"
import { useForm } from "react-hook-form"
import { Link, useNavigate, useSearchParams } from "react-router"
import { z } from "zod"

import { iniciarSesion } from "@/api/cuenta"
import { ErrorApi, mensajeDeError } from "@/api/errores"
import { CampoTrampa } from "@/components/CampoTrampa"
import { Campo } from "@/components/formulario/Campo"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { useAntispam } from "@/hooks/useAntispam"
import { hora } from "@/lib/formato"
import { contrasenaIngresada, correo } from "@/lib/validacion"
import { destinoSeguro } from "@/lib/volver"
import { ErrorFormulario, MarcoCuenta } from "@/paginas/cuenta/MarcoCuenta"

const esquema = z.object({ email: correo, password: contrasenaIngresada })
type Datos = z.infer<typeof esquema>

/**
 * Login de clientes y del admin. El admin va al panel; un cliente vuelve a donde estaba
 * (`?volver=/checkout`) o a Mi cuenta.
 */
export function Ingresar() {
  const navegar = useNavigate()
  const [parametros] = useSearchParams()
  const volver = parametros.get("volver")
  // Sin token: el gestor de contraseñas llena y envía al instante (solo campo trampa).
  const antispam = useAntispam(false)
  const [error, setError] = useState<string | null>(null)
  const { register, handleSubmit, formState } = useForm<Datos>({
    resolver: zodResolver(esquema),
    defaultValues: { email: "", password: "" },
  })

  async function enviar(datos: Datos) {
    setError(null)
    try {
      const sesion = await iniciarSesion(datos.email, datos.password, await antispam.encabezados())
      const destino = sesion.usuario.rol === "ADMIN" ? destinoSeguro(volver, "/admin") : destinoSeguro(volver)
      navegar(destino, { replace: true })
    } catch (e) {
      setError(mensajeLogin(e))
    }
  }

  const enlaceRegistro = volver ? `/registro?volver=${encodeURIComponent(volver)}` : "/registro"
  return (
    <MarcoCuenta titulo="Hola de nuevo" subtitulo="Entra para ver tus pedidos y pedir más rápido.">
      <form noValidate onSubmit={handleSubmit(enviar)} className="relative flex flex-col gap-4">
        <ErrorFormulario mensaje={error} />
        <Campo etiqueta="Correo" requerido error={formState.errors.email?.message}>
          {(props) => (
            <Input {...props} {...register("email")} type="email" autoComplete="email" className="h-11 bg-white" />
          )}
        </Campo>
        <Campo etiqueta="Contraseña" requerido error={formState.errors.password?.message}>
          {(props) => (
            <Input
              {...props}
              {...register("password")}
              type="password"
              autoComplete="current-password"
              className="h-11 bg-white"
            />
          )}
        </Campo>
        <Link to="/olvide-password" className="self-end text-sm font-semibold">
          ¿Olvidaste tu contraseña?
        </Link>
        <CampoTrampa {...antispam.campoTrampa} />
        <Button type="submit" className="h-11" disabled={formState.isSubmitting}>
          {formState.isSubmitting ? "Entrando…" : "Iniciar sesión"}
        </Button>
      </form>
      <p className="text-center text-sm text-muted-foreground">
        ¿Aún no tienes cuenta? <Link to={enlaceRegistro}>Créala aquí</Link>
      </p>
    </MarcoCuenta>
  )
}

function mensajeLogin(error: unknown): string {
  if (error instanceof ErrorApi && error.codigo === "CUENTA_BLOQUEADA") {
    const hasta = error.extra<string>("bloqueadaHasta")
    return hasta
      ? `Por seguridad bloqueamos tu cuenta por demasiados intentos. Vuelve a intentarlo después de las ${hora(hasta)} o restablece tu contraseña.`
      : error.message
  }
  return mensajeDeError(error)
}
