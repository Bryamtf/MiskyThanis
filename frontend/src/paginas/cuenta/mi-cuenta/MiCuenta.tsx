import { useState } from "react"
import { useNavigate } from "react-router"
import { toast } from "sonner"

import { cerrarSesion, reenviarVerificacion } from "@/api/cuenta"
import { mensajeDeError } from "@/api/errores"
import { useSesion } from "@/api/sesion"
import type { PerfilUsuario } from "@/api/tipos"
import { RequiereSesion } from "@/components/RequiereSesion"
import { Button } from "@/components/ui/button"
import { SeccionDatos } from "@/paginas/cuenta/mi-cuenta/SeccionDatos"
import { SeccionDireccion } from "@/paginas/cuenta/mi-cuenta/SeccionDireccion"
import { SeccionPassword } from "@/paginas/cuenta/mi-cuenta/SeccionPassword"
import { SeccionPedidos } from "@/paginas/cuenta/mi-cuenta/SeccionPedidos"

export function MiCuenta() {
  return (
    <RequiereSesion>
      <ContenidoMiCuenta />
    </RequiereSesion>
  )
}

function ContenidoMiCuenta() {
  const usuario = useSesion((s) => s.usuario)!
  const navegar = useNavigate()
  const [saliendo, setSaliendo] = useState(false)

  async function salir() {
    setSaliendo(true)
    try {
      await cerrarSesion()
    } catch {
      // La sesión local ya se olvidó; si el backend no respondió, la cookie vence sola.
    }
    navegar("/", { replace: true })
  }

  return (
    <div className="mx-auto flex max-w-3xl flex-col gap-6">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p className="text-sm text-muted-foreground">Mi cuenta</p>
          <h1 className="text-3xl font-semibold">Hola, {usuario.nombre.split(" ")[0]}</h1>
        </div>
        <Button variant="ghost" disabled={saliendo} onClick={() => void salir()}>
          Cerrar sesión
        </Button>
      </div>

      {!usuario.emailVerificado && <AvisoVerificacion usuario={usuario} />}

      <SeccionPedidos />
      <SeccionDatos usuario={usuario} />
      <SeccionDireccion />
      <SeccionPassword />
    </div>
  )
}

function AvisoVerificacion({ usuario }: { usuario: PerfilUsuario }) {
  const [enviado, setEnviado] = useState(false)
  async function reenviar() {
    setEnviado(true)
    try {
      await reenviarVerificacion(usuario.email)
      toast.success(`Te enviamos el enlace a ${usuario.email}.`)
    } catch (error) {
      setEnviado(false)
      toast.error(mensajeDeError(error))
    }
  }
  return (
    <div role="status" className="flex flex-wrap items-center justify-between gap-3 rounded-2xl bg-mango/15 p-4">
      <p className="text-sm">
        <strong>Confirma tu correo.</strong> Te enviamos un enlace a {usuario.email}.
      </p>
      <Button variant="secondary" size="sm" disabled={enviado} onClick={() => void reenviar()}>
        {enviado ? "Enviado" : "Reenviar correo"}
      </Button>
    </div>
  )
}
