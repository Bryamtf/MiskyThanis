import { useQuery } from "@tanstack/react-query"
import { ArrowLeftIcon, MessageCircleIcon } from "lucide-react"
import { Link, useParams } from "react-router"

import { consultaPedidoAdmin } from "@/api/admin"
import { mensajeDeError } from "@/api/errores"
import type { EstadoPedido } from "@/api/tipos"
import { EtiquetaEstadoPedido } from "@/components/tienda/EtiquetaEstadoPedido"
import { Button } from "@/components/ui/button"
import { Skeleton } from "@/components/ui/skeleton"
import { celularVisible, fechaHora, soles } from "@/lib/formato"
import { Tarjeta, Vacio } from "@/paginas/admin/componentes"
import { AccionesPedido } from "@/paginas/admin/pedidos/AccionesPedido"

const NOMBRE: Record<EstadoPedido, string> = {
  PENDIENTE: "Pedido recibido",
  CONFIRMADO: "Confirmado",
  EN_CAMINO: "En camino",
  ENTREGADO: "Entregado",
  CANCELADO: "Cancelado",
}

export function DetallePedido() {
  const id = Number(useParams().id)
  const pedido = useQuery(consultaPedidoAdmin(id))

  if (pedido.isPending) return <Skeleton className="h-96 rounded-2xl" />
  if (pedido.isError) return <Vacio>{mensajeDeError(pedido.error)}</Vacio>
  const p = pedido.data

  return (
    <div className="flex flex-col gap-4">
      <Link to="/admin/pedidos" className="inline-flex items-center gap-1 self-start text-sm font-semibold">
        <ArrowLeftIcon aria-hidden="true" className="size-4" /> Pedidos
      </Link>

      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-2xl font-semibold sm:text-3xl">{p.codigo}</h1>
            <EtiquetaEstadoPedido estado={p.estado} />
          </div>
          <p className="text-sm text-muted-foreground">
            {fechaHora(p.creadoEn)} · {p.usuarioId ? "Cliente registrado" : "Invitado"}
          </p>
        </div>
        <AccionesPedido detalle={p} />
      </div>

      {p.uniraHistorial && (
        <p className="rounded-xl bg-arandano/10 p-3 text-sm text-arandano">
          Al confirmar, este pedido unirá el historial de invitado a la cuenta.
        </p>
      )}
      {p.stockSuficiente === false && (
        <p role="alert" className="rounded-xl bg-fresa/10 p-3 text-sm font-semibold text-fresa">
          No hay stock suficiente para confirmarlo. Cancélalo con el motivo "Sin stock" y coordina con el cliente.
        </p>
      )}
      {p.estado === "CANCELADO" && (
        <p className="rounded-xl bg-muted p-3 text-sm">
          Cancelado
          {p.canceladoPor
            ? ` por ${p.canceladoPor === "CLIENTE" ? "el cliente" : p.canceladoPor === "SISTEMA" ? "el sistema" : "la tienda"}`
            : ""}
          {p.motivoCancelacion ? `: ${p.motivoCancelacion}` : ""}
        </p>
      )}

      <div className="grid gap-4 lg:grid-cols-[1fr_20rem]">
        <Tarjeta titulo="Productos">
          <ul className="flex flex-col divide-y divide-borde text-sm">
            {p.items.map((item) => (
              <li key={item.varianteId} className="flex items-start justify-between gap-3 py-2">
                <div>
                  <p className="font-semibold">
                    {item.cantidad} × {item.producto}
                    {item.variante ? ` (${item.variante})` : ""}
                  </p>
                  <p className="text-xs text-muted-foreground">{soles(item.precioUnitario)} c/u</p>
                  {item.stockActual !== null && (
                    <p className={item.alcanza ? "text-xs text-muted-foreground" : "text-xs font-semibold text-fresa"}>
                      Stock actual: {item.stockActual}
                      {item.alcanza ? "" : " · no alcanza"}
                    </p>
                  )}
                </div>
                <span className="font-semibold tabular-nums">{soles(item.subtotal)}</span>
              </li>
            ))}
          </ul>
          <div className="flex justify-between border-t border-borde pt-2 font-bold">
            <span>Total</span>
            <span className="tabular-nums">{soles(p.total)}</span>
          </div>
          <p className="text-xs text-muted-foreground">Delivery a coordinar por WhatsApp.</p>
        </Tarjeta>

        <div className="flex flex-col gap-4">
          <Tarjeta titulo="Cliente">
            <dl className="flex flex-col gap-1 text-sm">
              <dt className="sr-only">Nombre</dt>
              <dd className="font-semibold">
                <Link to={`/admin/clientes/${p.clienteId}`}>{p.nombreContacto}</Link>
              </dd>
              <dt className="sr-only">Celular</dt>
              <dd>+51 {celularVisible(p.telefonoContacto)}</dd>
              {p.emailContacto && (
                <>
                  <dt className="sr-only">Correo</dt>
                  <dd className="break-all text-muted-foreground">{p.emailContacto}</dd>
                </>
              )}
              <dt className="mt-2 font-semibold">Entrega</dt>
              <dd>{p.distrito}</dd>
              {p.direccion && <dd>{p.direccion}</dd>}
              {p.referencia && <dd className="text-muted-foreground">Ref.: {p.referencia}</dd>}
              {p.nota && (
                <>
                  <dt className="mt-2 font-semibold">Nota</dt>
                  <dd className="rounded-lg bg-mango/15 p-2">{p.nota}</dd>
                </>
              )}
            </dl>
            <Button asChild variant="secondary" className="h-10">
              <a href={p.whatsappClienteUrl} target="_blank" rel="noopener">
                <MessageCircleIcon aria-hidden="true" /> Escribir por WhatsApp
              </a>
            </Button>
          </Tarjeta>

          <Tarjeta titulo="Historial">
            <ol className="flex flex-col gap-2 text-sm">
              {p.historial.map((h, i) => (
                <li key={i}>
                  <p className="font-semibold">{NOMBRE[h.estadoNuevo]}</p>
                  <p className="text-xs text-muted-foreground">
                    {fechaHora(h.creadoEn)}
                    {h.nota ? ` · ${h.nota}` : ""}
                  </p>
                </li>
              ))}
            </ol>
            <a href={p.seguimientoUrl} target="_blank" rel="noopener" className="text-xs">
              Ver lo que ve el cliente
            </a>
          </Tarjeta>
        </div>
      </div>
    </div>
  )
}
