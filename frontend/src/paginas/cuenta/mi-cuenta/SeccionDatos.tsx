import { zodResolver } from "@hookform/resolvers/zod"
import { useQuery, useQueryClient } from "@tanstack/react-query"
import { useForm } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"

import { CLAVE_CUENTA, cambiarNombre } from "@/api/cuenta"
import { mensajeDeError } from "@/api/errores"
import { consultaContactoCuenta } from "@/api/pedidos"
import { actualizarUsuario } from "@/api/sesion"
import type { PerfilUsuario } from "@/api/tipos"
import { consultaEstadoTienda } from "@/api/tienda"
import { Campo } from "@/components/formulario/Campo"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { celularVisible } from "@/lib/formato"
import { aplicarErroresDelServidor, nombre } from "@/lib/validacion"
import { enlaceWhatsapp } from "@/lib/whatsapp"

const esquema = z.object({ nombre })
type Datos = z.infer<typeof esquema>

/** Nombre editable; el correo y el celular los cambia la tienda en la fase 1. */
export function SeccionDatos({ usuario }: { usuario: PerfilUsuario }) {
  const consultas = useQueryClient()
  const contacto = useQuery(consultaContactoCuenta)
  const { data: tienda } = useQuery(consultaEstadoTienda)
  const { register, handleSubmit, setError, reset, formState } = useForm<Datos>({
    resolver: zodResolver(esquema),
    values: { nombre: usuario.nombre },
  })

  async function guardar(datos: Datos) {
    try {
      const perfil = await cambiarNombre(datos.nombre)
      actualizarUsuario(perfil)
      reset({ nombre: perfil.nombre })
      // El cliente enlazado también cambió de nombre: el checkout lo precarga.
      void consultas.invalidateQueries({ queryKey: CLAVE_CUENTA })
      toast.success("Guardamos tu nombre.")
    } catch (error) {
      if (!aplicarErroresDelServidor(error, setError)) toast.error(mensajeDeError(error))
    }
  }

  const cambiarDatos = tienda?.whatsappTienda
    ? enlaceWhatsapp(
        tienda.whatsappTienda,
        `Hola, Misky Thani's. Quiero cambiar el correo o el celular de mi cuenta (${usuario.email}).`,
      )
    : null

  return (
    <section
      aria-labelledby="titulo-mis-datos"
      className="flex flex-col gap-4 rounded-2xl border border-borde bg-white p-5"
    >
      <h2 id="titulo-mis-datos" className="text-2xl font-semibold">
        Mis datos
      </h2>
      <form noValidate onSubmit={handleSubmit(guardar)} className="flex flex-col gap-4">
        <Campo etiqueta="Nombre" requerido error={formState.errors.nombre?.message}>
          {(props) => <Input {...props} {...register("nombre")} autoComplete="name" className="h-11 bg-white" />}
        </Campo>
        <dl className="grid gap-3 text-sm sm:grid-cols-2">
          <div>
            <dt className="font-semibold">Correo</dt>
            <dd className="text-muted-foreground">{usuario.email}</dd>
          </div>
          <div>
            <dt className="font-semibold">Celular</dt>
            <dd className="text-muted-foreground">
              {contacto.data?.telefono ? `+51 ${celularVisible(contacto.data.telefono)}` : "—"}
            </dd>
          </div>
        </dl>
        <p className="text-sm text-muted-foreground">
          ¿Necesitas cambiar tu correo o celular?{" "}
          {cambiarDatos ? (
            <a href={cambiarDatos} target="_blank" rel="noopener">
              Escríbenos por WhatsApp
            </a>
          ) : (
            "Escríbenos por WhatsApp"
          )}{" "}
          y lo actualizamos por ti.
        </p>
        <Button type="submit" className="self-start" disabled={!formState.isDirty || formState.isSubmitting}>
          {formState.isSubmitting ? "Guardando…" : "Guardar cambios"}
        </Button>
      </form>
    </section>
  )
}
