import { zodResolver } from "@hookform/resolvers/zod"
import { useInfiniteQuery, useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { ArrowLeftIcon, MessageCircleIcon } from "lucide-react"
import { useState } from "react"
import { useForm } from "react-hook-form"
import { Link, useParams } from "react-router"
import { toast } from "sonner"
import { z } from "zod"

import {
  cambiarCelularCliente,
  claveAdmin,
  consultaClienteAdmin,
  consultaPedidosAdmin,
  editarCliente,
} from "@/api/admin"
import { ErrorApi, mensajeDeError } from "@/api/errores"
import type { ClienteDetalleAdmin } from "@/api/tipos"
import { consultaDistritos } from "@/api/tienda"
import { Campo } from "@/components/formulario/Campo"
import { EtiquetaEstadoPedido } from "@/components/tienda/EtiquetaEstadoPedido"
import { Button } from "@/components/ui/button"
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog"
import { Input } from "@/components/ui/input"
import { Skeleton } from "@/components/ui/skeleton"
import { celularVisible, fecha, fechaHora, normalizarCelular, soles } from "@/lib/formato"
import { aplicarErroresDelServidor, nombre } from "@/lib/validacion"
import { enlaceWhatsapp } from "@/lib/whatsapp"
import { textoFrecuencia } from "@/paginas/admin/clientes/metricas"
import { Tarjeta, Vacio } from "@/paginas/admin/componentes"

export function DetalleCliente() {
  const id = Number(useParams().id)
  const cliente = useQuery(consultaClienteAdmin(id))
  const [cambiandoCelular, setCambiandoCelular] = useState(false)

  if (cliente.isPending) return <Skeleton className="h-96 rounded-2xl" />
  if (cliente.isError) return <Vacio>{mensajeDeError(cliente.error)}</Vacio>
  const c = cliente.data
  const m = c.metricas
  const saludo = `Hola, ${c.nombre.split(" ")[0]}. Te escribimos de Misky Thani's.`

  return (
    <div className="flex flex-col gap-4">
      <Link to="/admin/clientes" className="inline-flex items-center gap-1 self-start text-sm font-semibold">
        <ArrowLeftIcon aria-hidden="true" className="size-4" /> Clientes
      </Link>
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold sm:text-3xl">{c.nombre}</h1>
          <p className="text-sm text-muted-foreground">
            +51 {celularVisible(c.telefono)} ·{" "}
            {c.usuarioId
              ? `Registrado (${c.emailCuenta})`
              : c.usuarioPendienteId
                ? `Invitado · cuenta ${c.emailCuenta} esperando unirse`
                : "Invitado"}
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Button asChild variant="secondary">
            <a href={enlaceWhatsapp(c.telefono, saludo)} target="_blank" rel="noopener">
              <MessageCircleIcon aria-hidden="true" /> Escribir por WhatsApp
            </a>
          </Button>
          <Button variant="ghost" onClick={() => setCambiandoCelular(true)}>
            Cambiar celular
          </Button>
        </div>
      </div>

      {m?.dormido && (
        <p className="rounded-xl bg-arandano/10 p-3 text-sm text-arandano">
          Suele pedir {textoFrecuencia(m).toLowerCase()} y no pide hace {m.diasSinComprar} días. Buen momento para
          escribirle.
        </p>
      )}

      {m && (
        <dl className="grid grid-cols-2 gap-3 sm:grid-cols-4">
          <Cifra titulo="Pedidos entregados" valor={String(m.pedidosEntregados)} />
          <Cifra titulo="Total gastado" valor={soles(m.totalGastado)} />
          <Cifra titulo="Ticket promedio" valor={m.ticketPromedio === null ? "—" : soles(m.ticketPromedio)} />
          <Cifra titulo="Frecuencia" valor={textoFrecuencia(m)} />
          <Cifra titulo="Primera compra" valor={fecha(m.primeraCompraEn)} />
          <Cifra titulo="Última compra" valor={fecha(m.ultimaCompraEn)} />
          <Cifra titulo="Días sin comprar" valor={m.diasSinComprar === null ? "—" : String(m.diasSinComprar)} />
          <Cifra titulo="Cliente desde" valor={fecha(c.creadoEn)} />
        </dl>
      )}

      <div className="grid gap-4 lg:grid-cols-2">
        <DatosCliente cliente={c} />
        <PedidosDelCliente clienteId={c.id} />
      </div>

      {cambiandoCelular && <DialogoCelular cliente={c} onCerrar={() => setCambiandoCelular(false)} />}
    </div>
  )
}

function Cifra({ titulo, valor }: { titulo: string; valor: string }) {
  return (
    <div className="rounded-2xl border border-borde bg-white p-3">
      <dt className="text-xs text-muted-foreground">{titulo}</dt>
      <dd className="font-bold tabular-nums">{valor}</dd>
    </div>
  )
}

const esquemaDatos = z.object({
  nombre,
  distritoId: z.string(),
  direccion: z.string().trim().max(200, "La dirección admite hasta 200 caracteres"),
  referencia: z.string().trim().max(200, "La referencia admite hasta 200 caracteres"),
})
type DatosForm = z.infer<typeof esquemaDatos>

/** El admin puede corregir los datos de cualquier cliente, tenga cuenta o no. */
function DatosCliente({ cliente }: { cliente: ClienteDetalleAdmin }) {
  const consultas = useQueryClient()
  const distritos = useQuery(consultaDistritos)
  const { register, handleSubmit, setError, formState } = useForm<DatosForm>({
    resolver: zodResolver(esquemaDatos),
    values: {
      nombre: cliente.nombre,
      distritoId: cliente.distritoId ? String(cliente.distritoId) : "",
      direccion: cliente.direccion ?? "",
      referencia: cliente.referencia ?? "",
    },
  })

  async function guardar(datos: DatosForm) {
    try {
      const guardado = await editarCliente(cliente.id, {
        nombre: datos.nombre,
        distritoId: datos.distritoId ? Number(datos.distritoId) : undefined,
        direccion: datos.direccion || undefined,
        referencia: datos.referencia || undefined,
      })
      consultas.setQueryData(claveAdmin.cliente(cliente.id), guardado)
      void consultas.invalidateQueries({ queryKey: claveAdmin.clientes })
      toast.success("Guardamos los datos del cliente.")
    } catch (error) {
      if (!aplicarErroresDelServidor(error, setError)) toast.error(mensajeDeError(error))
    }
  }

  return (
    <Tarjeta titulo="Datos">
      <form noValidate onSubmit={handleSubmit(guardar)} className="flex flex-col gap-3">
        <Campo etiqueta="Nombre" requerido error={formState.errors.nombre?.message}>
          {(props) => <Input {...props} {...register("nombre")} className="h-10 bg-white" />}
        </Campo>
        <Campo etiqueta="Distrito" error={formState.errors.distritoId?.message}>
          {(props) => (
            <select
              {...props}
              {...register("distritoId")}
              className="h-10 w-full rounded-md border border-input bg-white px-3"
            >
              <option value="">Sin distrito</option>
              {distritos.data?.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.nombre}
                </option>
              ))}
            </select>
          )}
        </Campo>
        <Campo etiqueta="Dirección" error={formState.errors.direccion?.message}>
          {(props) => <Input {...props} {...register("direccion")} className="h-10 bg-white" />}
        </Campo>
        <Campo etiqueta="Referencia" error={formState.errors.referencia?.message}>
          {(props) => <Input {...props} {...register("referencia")} className="h-10 bg-white" />}
        </Campo>
        <Button type="submit" className="self-start" disabled={!formState.isDirty || formState.isSubmitting}>
          Guardar cambios
        </Button>
      </form>
    </Tarjeta>
  )
}

function PedidosDelCliente({ clienteId }: { clienteId: number }) {
  const pedidos = useInfiniteQuery(consultaPedidosAdmin({ estado: null, q: "", desde: "", hasta: "", clienteId }))
  const lista = pedidos.data?.pages.flatMap((p) => p.contenido) ?? []
  return (
    <Tarjeta titulo="Pedidos">
      {pedidos.isPending ? (
        <Skeleton className="h-24" />
      ) : lista.length === 0 ? (
        <Vacio>Sin pedidos.</Vacio>
      ) : (
        <ul className="flex flex-col divide-y divide-borde text-sm">
          {lista.map((p) => (
            <li key={p.id}>
              <Link to={`/admin/pedidos/${p.id}`} className="flex items-center justify-between gap-2 py-2 no-underline">
                <span>
                  <span className="font-semibold text-verde-900">{p.codigo}</span>
                  <span className="block text-xs text-muted-foreground">{fechaHora(p.creadoEn)}</span>
                </span>
                <span className="flex items-center gap-2">
                  <EtiquetaEstadoPedido estado={p.estado} />
                  <span className="font-semibold tabular-nums">{soles(p.total)}</span>
                </span>
              </Link>
            </li>
          ))}
        </ul>
      )}
      {pedidos.hasNextPage && (
        <Button variant="ghost" size="sm" onClick={() => void pedidos.fetchNextPage()}>
          Ver más
        </Button>
      )}
    </Tarjeta>
  )
}

/**
 * Cambiar el celular. Si el nuevo ya es de otro cliente, se ofrece unir los dos
 * historiales en este (los pedidos del otro pasan aquí y el otro se elimina).
 */
function DialogoCelular({ cliente, onCerrar }: { cliente: ClienteDetalleAdmin; onCerrar: () => void }) {
  const consultas = useQueryClient()
  const [texto, setTexto] = useState("")
  const [error, setError] = useState<string | null>(null)
  const [otro, setOtro] = useState<{ id: number; nombre: string } | null>(null)
  const celular = normalizarCelular(texto)

  const cambiar = useMutation({
    mutationFn: (unir: boolean) => cambiarCelularCliente(cliente.id, celular!, unir),
    onSuccess: (guardado) => {
      consultas.setQueryData(claveAdmin.cliente(cliente.id), guardado)
      void consultas.invalidateQueries({ queryKey: claveAdmin.todo })
      toast.success(otro ? "Unimos los dos historiales." : "Cambiamos el celular.")
      onCerrar()
    },
    onError: (e) => {
      if (e instanceof ErrorApi && e.codigo === "TELEFONO_EN_USO") {
        setOtro({ id: e.extra<number>("clienteId")!, nombre: e.extra<string>("nombre") ?? "otro cliente" })
        setError(null)
      } else {
        setError(mensajeDeError(e))
      }
    },
  })

  return (
    <Dialog open onOpenChange={(abierto) => !abierto && onCerrar()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Cambiar celular de {cliente.nombre}</DialogTitle>
          <DialogDescription>Hoy: +51 {celularVisible(cliente.telefono)}</DialogDescription>
        </DialogHeader>
        <form
          className="flex flex-col gap-3"
          onSubmit={(e) => {
            e.preventDefault()
            if (celular) cambiar.mutate(Boolean(otro))
          }}
        >
          <Campo
            etiqueta="Celular nuevo"
            requerido
            error={texto && !celular ? "Escribe un celular de 9 dígitos que empiece con 9" : (error ?? undefined)}
          >
            {(props) => (
              <Input
                {...props}
                value={texto}
                inputMode="tel"
                placeholder="987 654 321"
                onChange={(e) => {
                  setTexto(e.target.value)
                  setOtro(null)
                }}
                className="h-11 bg-white"
              />
            )}
          </Campo>
          {otro && (
            <p role="alert" className="rounded-lg bg-mango/15 p-3 text-sm">
              Ese celular ya es de <Link to={`/admin/clientes/${otro.id}`}>{otro.nombre}</Link>. Si es la misma persona,
              puedes unir los dos historiales aquí: sus pedidos pasan a {cliente.nombre} y el otro cliente se elimina.
            </p>
          )}
          <DialogFooter>
            <Button type="button" variant="ghost" onClick={onCerrar}>
              Cancelar
            </Button>
            <Button type="submit" disabled={!celular || cambiar.isPending}>
              {otro ? "Unir historiales" : "Cambiar celular"}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  )
}
