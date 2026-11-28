import { useQueryClient } from "@tanstack/react-query"
import { CheckCircle2Icon, Loader2Icon } from "lucide-react"
import { useEffect, useRef, useState } from "react"
import { Link, useSearchParams } from "react-router"

import { CLAVE_CUENTA, verificarEmail } from "@/api/cuenta"
import { ErrorApi, mensajeDeError } from "@/api/errores"
import { actualizarUsuario, useSesion } from "@/api/sesion"
import { Button } from "@/components/ui/button"
import { MarcoCuenta } from "@/paginas/cuenta/MarcoCuenta"

type Estado = "verificando" | "listo" | "vencido" | "error"

/** Enlace del correo de bienvenida: /verificar-email?token=… */
export function VerificarEmail() {
  const [parametros] = useSearchParams()
  const token = parametros.get("token") ?? ""
  const consultas = useQueryClient()
  const [estado, setEstado] = useState<Estado>(token ? "verificando" : "vencido")
  const [mensaje, setMensaje] = useState("")
  // El token sirve una sola vez: en desarrollo React monta dos veces y la segunda
  // llamada fallaría aunque la primera haya funcionado.
  const enviado = useRef(false)

  useEffect(() => {
    if (!token || enviado.current) return
    enviado.current = true
    verificarEmail(token)
      .then(() => {
        setEstado("listo")
        const usuario = useSesion.getState().usuario
        if (usuario) actualizarUsuario({ ...usuario, emailVerificado: true })
        void consultas.invalidateQueries({ queryKey: CLAVE_CUENTA })
      })
      .catch((error: unknown) => {
        if (error instanceof ErrorApi && error.codigo === "TOKEN_INVALIDO") {
          setEstado("vencido")
        } else {
          setEstado("error")
          setMensaje(mensajeDeError(error))
        }
      })
  }, [consultas, token])

  if (estado === "verificando") {
    return (
      <MarcoCuenta titulo="Confirmando tu correo…">
        <Loader2Icon aria-hidden="true" className="size-10 animate-spin self-center text-verde-700" />
      </MarcoCuenta>
    )
  }
  if (estado === "listo") {
    return (
      <MarcoCuenta titulo="¡Correo confirmado!" subtitulo="Gracias. Tu cuenta ya está lista.">
        <CheckCircle2Icon aria-hidden="true" className="size-12 self-center text-verde-500" />
        <Button asChild className="h-11">
          <Link to="/cuenta" replace>
            Ir a mi cuenta
          </Link>
        </Button>
      </MarcoCuenta>
    )
  }
  return (
    <MarcoCuenta
      titulo={estado === "vencido" ? "El enlace ya no sirve" : "No pudimos confirmar tu correo"}
      subtitulo={
        estado === "vencido" ? "Venció o ya se usó. Desde Mi cuenta puedes pedir uno nuevo (dura 24 horas)." : mensaje
      }
    >
      <Button asChild className="h-11">
        <Link to="/cuenta">Ir a mi cuenta</Link>
      </Button>
    </MarcoCuenta>
  )
}
