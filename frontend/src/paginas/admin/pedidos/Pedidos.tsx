import { useInfiniteQuery } from "@tanstack/react-query"
import { AlertTriangleIcon, SearchIcon } from "lucide-react"
import { Link, useSearchParams } from "react-router"

import { consultaPedidosAdmin } from "@/api/admin"
import { mensajeDeError } from "@/api/errores"
import type { EstadoPedido } from "@/api/tipos"
import { EtiquetaEstadoPedido } from "@/components/tienda/EtiquetaEstadoPedido"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { Skeleton } from "@/components/ui/skeleton"
import { useRetrasado } from "@/hooks/useRetrasado"
import { celularVisible, fechaHora, soles } from "@/lib/formato"
import { Encabezado, Pildoras, Vacio } from "@/paginas/admin/componentes"
import { BotonAvanzar, BotonConfirmar } from "@/paginas/admin/pedidos/AccionesPedido"

const ESTADOS: { valor: EstadoPedido | "TODOS"; texto: string }[] = [
  { valor: "TODOS", texto: "Todos" },
  { valor: "PENDIENTE", texto: "Pendientes" },
  { valor: "CONFIRMADO", texto: "Confirmados" },
  { valor: "EN_CAMINO", texto: "En camino" },
  { valor: "ENTREGADO", texto: "Entregados" },
  { valor: "CANCELADO", texto: "Cancelados" },
]

/** Pedidos con filtros en la URL (?estado=&q=&desde=&hasta=). Los pendientes, del más antiguo. */
export function Pedidos() {
  const [parametros, setParametros] = useSearchParams()
  const estado = (parametros.get("estado") as EstadoPedido | null) ?? null
  const q = parametros.get("q") ?? ""
  const desde = parametros.get("desde") ?? ""
  const hasta = parametros.get("hasta") ?? ""
  const qRetrasado = useRetrasado(q)
  const pedidos = useInfiniteQuery(consultaPedidosAdmin({ estado, q: qRetrasado.trim(), desde, hasta }))
  const lista = pedidos.data?.pages.flatMap((p) => p.contenido) ?? []

  function cambiar(clave: string, valor: string | null) {
    setParametros(
      (actuales) => {
        const nuevos = new URLSearchParams(actuales)
        if (valor) nuevos.set(clave, valor)
        else nuevos.delete(clave)
        return nuevos
      },
      { replace: true },
    )
  }

  return (
    <div className="flex flex-col gap-4">
      <Encabezado titulo="Pedidos" subtitulo="Confirma, despacha y entrega. Cada paso queda en el historial." />

      <Pildoras
        etiqueta="Estado"
        opciones={ESTADOS}
        valor={estado ?? "TODOS"}
        onCambiar={(v) => cambiar("estado", v === "TODOS" ? null : v)}
      />
      <div className="flex flex-wrap items-end gap-3">
        <label className="relative min-w-56 flex-1">
          <span className="sr-only">Buscar pedido</span>
          <SearchIcon
            aria-hidden="true"
            className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground"
          />
          <Input
            type="search"
            value={q}
            placeholder="Código, celular o nombre"
            onChange={(e) => cambiar("q", e.target.value)}
            className="h-10 bg-white pl-9"
          />
        </label>
        <div className="flex gap-2">
          <div className="flex flex-col gap-1">
            <Label htmlFor="desde" className="text-xs">
              Desde
            </Label>
            <Input
              id="desde"
              type="date"
              value={desde}
              onChange={(e) => cambiar("desde", e.target.value)}
              className="h-10 bg-white"
            />
          </div>
          <div className="flex flex-col gap-1">
            <Label htmlFor="hasta" className="text-xs">
              Hasta
            </Label>
            <Input
              id="hasta"
              type="date"
              value={hasta}
              onChange={(e) => cambiar("hasta", e.target.value)}
              className="h-10 bg-white"
            />
          </div>
        </div>
      </div>

      {pedidos.isPending ? (
        <Skeleton className="h-64 rounded-2xl" />
      ) : pedidos.isError ? (
        <Vacio>{mensajeDeError(pedidos.error)}</Vacio>
      ) : lista.length === 0 ? (
        <Vacio>No hay pedidos con ese filtro.</Vacio>
      ) : (
        <ul className="flex flex-col gap-2">
          {lista.map((p) => (
            <li
              key={p.id}
              className="flex flex-wrap items-center gap-3 rounded-2xl border border-borde bg-white p-3 sm:p-4"
            >
              <Link to={`/admin/pedidos/${p.id}`} className="min-w-0 flex-1 no-underline">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="font-bold text-verde-900">{p.codigo}</span>
                  <EtiquetaEstadoPedido estado={p.estado} />
                  {p.conCuenta && <span className="text-xs text-muted-foreground">Registrado</span>}
                </div>
                <p className="truncate text-sm text-texto">
                  {p.nombreContacto} · {celularVisible(p.telefonoContacto)} · {p.distrito}
                </p>
                <p className="text-xs text-muted-foreground">
                  {fechaHora(p.creadoEn)} · {p.unidades} {p.unidades === 1 ? "producto" : "productos"} ·{" "}
                  <span className="font-bold text-texto">{soles(p.total)}</span>
                </p>
                {p.stockSuficiente === false && (
                  <p className="flex items-center gap-1 text-xs font-semibold text-fresa">
                    <AlertTriangleIcon aria-hidden="true" className="size-3.5" /> Sin stock suficiente para confirmar
                  </p>
                )}
                {p.uniraHistorial && (
                  <p className="text-xs text-arandano">Al confirmar unirá el historial de invitado</p>
                )}
              </Link>
              {p.estado === "PENDIENTE" ? <BotonConfirmar pedido={p} /> : <BotonAvanzar pedido={p} />}
            </li>
          ))}
        </ul>
      )}
      {pedidos.hasNextPage && (
        <Button
          variant="secondary"
          className="self-center"
          disabled={pedidos.isFetchingNextPage}
          onClick={() => void pedidos.fetchNextPage()}
        >
          Ver más
        </Button>
      )}
    </div>
  )
}
