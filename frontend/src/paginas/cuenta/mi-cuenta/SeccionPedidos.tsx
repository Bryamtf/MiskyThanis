import { useInfiniteQuery, useQuery } from "@tanstack/react-query"
import { useState } from "react"
import { Link, useNavigate } from "react-router"
import { toast } from "sonner"

import { consultaMiPedido, consultaMisPedidos } from "@/api/cuenta"
import { mensajeDeError } from "@/api/errores"
import type { MiPedidoResumen } from "@/api/tipos"
import { EtiquetaEstadoPedido } from "@/components/tienda/EtiquetaEstadoPedido"
import { Button } from "@/components/ui/button"
import { Skeleton } from "@/components/ui/skeleton"
import { fechaHora, soles } from "@/lib/formato"
import { volverAPedir } from "@/paginas/cuenta/volverAPedir"
import { ResumenItems } from "@/paginas/tienda/seguimiento/ResumenItems"

export function SeccionPedidos() {
  const pedidos = useInfiniteQuery(consultaMisPedidos)
  const lista = pedidos.data?.pages.flatMap((p) => p.contenido) ?? []

  return (
    <section aria-labelledby="titulo-mis-pedidos" className="flex flex-col gap-3">
      <h2 id="titulo-mis-pedidos" className="text-2xl font-semibold">
        Mis pedidos
      </h2>
      {pedidos.isPending ? (
        <Skeleton className="h-24 rounded-2xl" />
      ) : pedidos.isError ? (
        <p className="text-muted-foreground">{mensajeDeError(pedidos.error)}</p>
      ) : lista.length === 0 ? (
        <div className="flex flex-col items-start gap-2 rounded-2xl border border-borde bg-white p-5">
          <p className="text-muted-foreground">Todavía no tienes pedidos con esta cuenta.</p>
          <Button asChild variant="secondary">
            <Link to="/#catalogo">Ver catálogo</Link>
          </Button>
        </div>
      ) : (
        <ul className="flex flex-col gap-3">
          {lista.map((pedido) => (
            <FilaPedido key={pedido.codigo} pedido={pedido} />
          ))}
        </ul>
      )}
      {pedidos.hasNextPage && (
        <Button
          variant="secondary"
          className="self-start"
          disabled={pedidos.isFetchingNextPage}
          onClick={() => void pedidos.fetchNextPage()}
        >
          Ver pedidos anteriores
        </Button>
      )}
    </section>
  )
}

function FilaPedido({ pedido }: { pedido: MiPedidoResumen }) {
  const navegar = useNavigate()
  const [abierto, setAbierto] = useState(false)
  const [reponiendo, setReponiendo] = useState(false)
  const detalle = useQuery({ ...consultaMiPedido(pedido.codigo), enabled: abierto || reponiendo })
  const otros = pedido.productos - 1

  async function pedirDeNuevo() {
    setReponiendo(true)
    try {
      const datos = detalle.data ?? (await detalle.refetch()).data
      if (!datos) throw detalle.error
      const { agregados, omitidos } = await volverAPedir(datos)
      if (omitidos.length > 0) toast.warning(`Ya no vendemos: ${omitidos.join(", ")}.`)
      if (agregados > 0) navegar("/carrito")
      else if (omitidos.length === 0) toast.info("Esos productos ya están en tu pedido.")
    } catch (error) {
      toast.error(mensajeDeError(error))
    } finally {
      setReponiendo(false)
    }
  }

  return (
    <li className="flex flex-col gap-3 rounded-2xl border border-borde bg-white p-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <p className="font-bold text-verde-900">{pedido.codigo}</p>
          <p className="text-sm text-muted-foreground">{fechaHora(pedido.creadoEn)}</p>
        </div>
        <EtiquetaEstadoPedido estado={pedido.estado} />
      </div>
      <p className="text-sm">
        {pedido.primerProducto}
        {otros > 0 ? ` y ${otros} ${otros === 1 ? "producto más" : "productos más"}` : ""} ·{" "}
        <span className="font-bold tabular-nums">{soles(pedido.total)}</span>
      </p>

      {abierto && (
        <div id={`detalle-${pedido.codigo}`} className="rounded-xl bg-muted/50 p-3">
          {detalle.data ? (
            <div className="flex flex-col gap-3">
              <ResumenItems pedido={detalle.data.pedido} />
              {detalle.data.direccion && (
                <p className="text-sm text-muted-foreground">
                  Entrega: {detalle.data.direccion}
                  {detalle.data.referencia ? ` (${detalle.data.referencia})` : ""}
                </p>
              )}
              <Link to={`/seguimiento/${detalle.data.tokenSeguimiento}`} className="text-sm font-semibold">
                Ver seguimiento
              </Link>
            </div>
          ) : detalle.isError ? (
            <p className="text-sm text-muted-foreground">{mensajeDeError(detalle.error)}</p>
          ) : (
            <Skeleton className="h-16" />
          )}
        </div>
      )}

      <div className="flex flex-wrap gap-2">
        <Button
          variant="secondary"
          size="sm"
          aria-expanded={abierto}
          aria-controls={`detalle-${pedido.codigo}`}
          onClick={() => setAbierto((a) => !a)}
        >
          {abierto ? "Ocultar" : "Ver detalle"}
        </Button>
        <Button size="sm" disabled={reponiendo} onClick={() => void pedirDeNuevo()}>
          {reponiendo ? "Agregando…" : "Volver a pedir"}
        </Button>
      </div>
    </li>
  )
}
