import { zodResolver } from "@hookform/resolvers/zod"
import { useQuery, useQueryClient } from "@tanstack/react-query"
import { useEffect, useRef, useState } from "react"
import { useForm, useWatch } from "react-hook-form"
import { Link, Navigate, useNavigate } from "react-router"
import { toast } from "sonner"

import { ErrorApi, mensajeDeError } from "@/api/errores"
import { consultaCarritoValidado, consultaContactoCuenta, crearPedido } from "@/api/pedidos"
import { guardarSesion, useSesion } from "@/api/sesion"
import { consultaDistritos, consultaEstadoTienda } from "@/api/tienda"
import { CampoTrampa } from "@/components/CampoTrampa"
import { Campo } from "@/components/formulario/Campo"
import { Button } from "@/components/ui/button"
import { Checkbox } from "@/components/ui/checkbox"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { Textarea } from "@/components/ui/textarea"
import { lineasDelCarrito, useCarrito } from "@/estado/carrito"
import { useAntispam } from "@/hooks/useAntispam"
import { celularVisible, proximaApertura, soles } from "@/lib/formato"
import { enlaceIngresar } from "@/lib/volver"
import { aplicarErroresDelServidor } from "@/lib/validacion"
import {
  armarSolicitud,
  claveWhatsappPendiente,
  DATOS_VACIOS,
  ERRORES_DE_CAMPO,
  ERRORES_DEL_CARRITO,
  esquemaCheckout,
  type DatosCheckout,
} from "@/paginas/tienda/checkout/solicitud"

/** Datos del pedido: contacto, distrito, dirección y, opcionalmente, crear la cuenta. */
export function Checkout() {
  // Solo si se entra con el carrito vacío: al enviar el pedido el carrito se vacía, y en
  // ese momento hay que ir a "pedido enviado", no de vuelta al carrito.
  const [vacioAlEntrar] = useState(() => useCarrito.getState().items.length === 0)
  if (vacioAlEntrar) return <Navigate to="/carrito" replace />
  return <FormularioCheckout />
}

function FormularioCheckout() {
  const navegar = useNavigate()
  const consultas = useQueryClient()
  const items = useCarrito((estado) => estado.items)
  const vaciar = useCarrito((estado) => estado.vaciar)
  const sesion = useSesion()
  const conSesion = sesion.estado === "autenticado"
  const contacto = useQuery({ ...consultaContactoCuenta, enabled: conSesion })
  const celularFijo = conSesion && contacto.data?.telefono ? contacto.data.telefono : null

  const distritos = useQuery(consultaDistritos)
  const tienda = useQuery(consultaEstadoTienda)
  const validacion = useQuery(consultaCarritoValidado(lineasDelCarrito(items)))
  const antispam = useAntispam()
  const [errorGeneral, setErrorGeneral] = useState<string | null>(null)
  // El correo ya tiene cuenta: se ofrece entrar y volver aquí, con el carrito intacto.
  const [correoConCuenta, setCorreoConCuenta] = useState(false)

  // Las reglas dependen de si hay sesión, que se sabe después del primer render: el
  // resolver lee el valor vigente en cada validación. "raw": se reciben los textos tal
  // cual se escribieron (armarSolicitud los limpia).
  const celularFijoActual = useRef(celularFijo)
  useEffect(() => {
    celularFijoActual.current = celularFijo
  }, [celularFijo])
  const formulario = useForm<DatosCheckout>({
    resolver: (valores, contexto, opciones) =>
      zodResolver(esquemaCheckout(celularFijoActual.current !== null), undefined, { raw: true })(
        valores,
        contexto,
        opciones,
      ),
    defaultValues: DATOS_VACIOS,
  })
  const { register, handleSubmit, setError, reset, setValue, control, formState } = formulario
  const crearCuenta = useWatch({ control, name: "crearCuenta" })

  // Con sesión, se precargan nombre y dirección (una sola vez, sin pisar lo que ya se escribió).
  useEffect(() => {
    if (!conSesion || !contacto.data || formState.isDirty) return
    reset({
      ...DATOS_VACIOS,
      nombre: contacto.data.nombre ?? sesion.usuario?.nombre ?? "",
      distritoId: contacto.data.distritoId ? String(contacto.data.distritoId) : "",
      direccion: contacto.data.direccion ?? "",
      referencia: contacto.data.referencia ?? "",
    })
  }, [conSesion, contacto.data, formState.isDirty, reset, sesion.usuario?.nombre])

  async function enviar(datos: DatosCheckout) {
    setErrorGeneral(null)
    const lineas = lineasDelCarrito(items)
    try {
      // El total que se manda es el que se acaba de mostrar: si el backend calcula otro, avisa.
      const actual = await consultas.fetchQuery(consultaCarritoValidado(lineas))
      if (!actual.valido) {
        toast.error("Revisa tu pedido antes de enviarlo.")
        navegar("/carrito")
        return
      }
      const creado = await crearPedido(
        armarSolicitud(datos, lineas, Number(actual.total), celularFijo !== null),
        await antispam.encabezados(),
      )
      if (creado.sesion) guardarSesion(creado.sesion)
      vaciar()
      // Primero la pantalla de "pedido enviado"; desde ahí se abre WhatsApp. Al volver con
      // "atrás", el cliente cae en esa pantalla con su código y el enlace de seguimiento.
      sessionStorage.setItem(claveWhatsappPendiente(creado.tokenSeguimiento), creado.whatsappUrl)
      navegar(`/pedido-enviado/${creado.tokenSeguimiento}`, { replace: true })
    } catch (error) {
      manejarError(error)
    }
  }

  function manejarError(error: unknown) {
    if (!(error instanceof ErrorApi)) {
      setErrorGeneral(mensajeDeError(error))
      return
    }
    if (ERRORES_DEL_CARRITO.has(error.codigo)) {
      void consultas.invalidateQueries({ queryKey: ["carrito"] })
      toast.error(error.message)
      navegar("/carrito")
      return
    }
    const deCampo = ERRORES_DE_CAMPO[error.codigo]
    if (deCampo) {
      setError(deCampo.campo, { type: "server", message: deCampo.mensaje ?? error.message }, { shouldFocus: true })
      if (error.codigo === "EMAIL_YA_REGISTRADO") setCorreoConCuenta(true)
      return
    }
    if (!aplicarErroresDelServidor(error, setError)) setErrorGeneral(mensajeDeError(error))
  }

  const cerrada = tienda.data && !tienda.data.abierta
  const total = validacion.data?.total

  return (
    <div className="grid gap-8 lg:grid-cols-[1fr_22rem]">
      <form
        noValidate
        onSubmit={handleSubmit(enviar)}
        aria-labelledby="titulo-checkout"
        className="relative flex flex-col gap-5"
      >
        <div>
          <h1 id="titulo-checkout" className="text-3xl font-semibold">
            Tus datos
          </h1>
          <p className="text-muted-foreground">Con ellos coordinamos la entrega por WhatsApp.</p>
        </div>

        {errorGeneral && (
          <p role="alert" className="rounded-lg bg-fresa/10 p-3 text-sm font-semibold text-fresa">
            {errorGeneral}
          </p>
        )}

        <Campo etiqueta="Nombre" requerido error={formState.errors.nombre?.message}>
          {(props) => <Input {...props} {...register("nombre")} autoComplete="name" className="h-11 bg-white" />}
        </Campo>

        {celularFijo ? (
          <div className="flex flex-col gap-1">
            <p className="text-sm font-semibold">Celular (WhatsApp)</p>
            <p className="rounded-lg bg-muted px-3 py-2.5">+51 {celularVisible(celularFijo)}</p>
            <p className="text-xs text-muted-foreground">Es el de tu cuenta. Para cambiarlo, escríbenos.</p>
          </div>
        ) : (
          <Campo
            etiqueta="Celular (WhatsApp)"
            requerido
            ayuda="Te escribiremos a este número para confirmar tu pedido."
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
        )}

        <Campo
          etiqueta="Distrito"
          requerido
          ayuda="Por ahora entregamos solo en estos distritos."
          error={formState.errors.distritoId?.message}
        >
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
        <Campo
          etiqueta="Referencia"
          ayuda="Por ejemplo: frente al parque."
          error={formState.errors.referencia?.message}
        >
          {(props) => <Input {...props} {...register("referencia")} className="h-11 bg-white" />}
        </Campo>
        <Campo etiqueta="Nota" ayuda="¿Algo que debamos saber?" error={formState.errors.nota?.message}>
          {(props) => <Textarea {...props} {...register("nota")} rows={3} className="bg-white" />}
        </Campo>

        {conSesion ? (
          <p className="text-sm text-muted-foreground">
            Te enviaremos el resumen a <strong>{sesion.usuario?.email}</strong>.
          </p>
        ) : (
          <>
            <Campo
              etiqueta="Correo"
              requerido={crearCuenta}
              ayuda={crearCuenta ? undefined : "Opcional: te enviamos el resumen y el enlace de seguimiento."}
              error={formState.errors.email?.message}
            >
              {(props) => (
                <Input {...props} {...register("email")} type="email" autoComplete="email" className="h-11 bg-white" />
              )}
            </Campo>

            <div className="flex items-start gap-3 rounded-xl border border-borde bg-white p-4">
              <Checkbox
                id="crear-cuenta"
                checked={crearCuenta}
                onCheckedChange={(valor) => setValue("crearCuenta", valor === true, { shouldDirty: true })}
                className="mt-0.5"
              />
              <div className="flex flex-1 flex-col gap-1">
                <Label htmlFor="crear-cuenta" className="font-bold">
                  Crear mi cuenta con estos datos
                </Label>
                <p className="text-sm text-muted-foreground">Guarda tu dirección y revisa tus pedidos.</p>
                {crearCuenta && (
                  <div className="mt-2">
                    <Campo
                      etiqueta="Contraseña"
                      requerido
                      ayuda="De 8 a 64 caracteres."
                      error={formState.errors.password?.message}
                    >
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
                  </div>
                )}
              </div>
            </div>
          </>
        )}

        {correoConCuenta && (
          <Button asChild variant="secondary" className="h-11">
            <Link to={enlaceIngresar("/checkout")}>Iniciar sesión y seguir con mi pedido</Link>
          </Button>
        )}

        <CampoTrampa {...antispam.campoTrampa} />

        {cerrada && (
          <p className="rounded-lg bg-mango/15 p-3 text-sm">
            La tienda está cerrada.
            {tienda.data?.proximaApertura ? ` Abrimos ${proximaApertura(tienda.data.proximaApertura)}.` : ""} Tus datos
            y tu pedido quedan aquí hasta entonces.
          </p>
        )}

        <Button type="submit" className="h-12 text-base" disabled={formState.isSubmitting || cerrada}>
          {formState.isSubmitting
            ? "Enviando…"
            : `Enviar pedido por WhatsApp${total != null ? ` · ${soles(total)}` : ""}`}
        </Button>
        <p className="text-center text-xs text-muted-foreground">
          Se abrirá WhatsApp con tu pedido escrito. Envía el mensaje para que lo confirmemos.
        </p>
      </form>

      <aside
        aria-label="Tu pedido"
        className="flex h-fit flex-col gap-3 rounded-2xl border border-borde bg-white p-5 lg:sticky lg:top-20"
      >
        <h2 className="text-xl font-semibold">Tu pedido</h2>
        <ul className="flex flex-col gap-2 text-sm">
          {(validacion.data?.items ?? []).map((item) => (
            <li key={item.varianteId} className="flex justify-between gap-3">
              <span>
                {item.cantidad} × {item.producto}
                {item.variante ? ` (${item.variante})` : ""}
              </span>
              <span className="tabular-nums">{item.subtotal != null ? soles(item.subtotal) : "—"}</span>
            </li>
          ))}
        </ul>
        <div className="flex justify-between border-t border-borde pt-2 font-bold">
          <span>Total</span>
          <span className="tabular-nums">{total != null ? soles(total) : "…"}</span>
        </div>
        <p className="text-xs text-muted-foreground">Delivery a coordinar por WhatsApp.</p>
        <Link to="/carrito" className="text-sm font-semibold">
          Cambiar mi pedido
        </Link>
      </aside>
    </div>
  )
}
