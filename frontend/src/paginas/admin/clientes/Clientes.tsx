import { useInfiniteQuery } from "@tanstack/react-query"
import { MoonIcon, SearchIcon } from "lucide-react"
import { Link, useSearchParams } from "react-router"

import { consultaClientesAdmin, type OrdenClientes } from "@/api/admin"
import { mensajeDeError } from "@/api/errores"
import { Button } from "@/components/ui/button"
import { Checkbox } from "@/components/ui/checkbox"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { Skeleton } from "@/components/ui/skeleton"
import { useRetrasado } from "@/hooks/useRetrasado"
import { celularVisible, fecha, soles } from "@/lib/formato"
import { textoFrecuencia } from "@/paginas/admin/clientes/metricas"
import { Encabezado, Pildoras, Vacio } from "@/paginas/admin/componentes"

const ORDENES: { valor: OrdenClientes; texto: string }[] = [
  { valor: "ULTIMO_PEDIDO", texto: "Último pedido" },
  { valor: "GASTO", texto: "Total gastado" },
  { valor: "PEDIDOS", texto: "N.º de pedidos" },
  { valor: "FRECUENCIA", texto: "Frecuencia" },
]

/** Registrados e invitados, con sus métricas de compra (solo pedidos entregados). */
export function Clientes() {
  const [parametros, setParametros] = useSearchParams()
  const q = parametros.get("q") ?? ""
  const orden = (parametros.get("orden") as OrdenClientes | null) ?? "ULTIMO_PEDIDO"
  const dormidos = parametros.get("dormidos") === "1"
  const qRetrasado = useRetrasado(q)
  const clientes = useInfiniteQuery(consultaClientesAdmin(qRetrasado.trim(), orden, dormidos))
  const lista = clientes.data?.pages.flatMap((p) => p.contenido) ?? []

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
      <Encabezado titulo="Clientes" subtitulo="Registrados e invitados, con sus métricas de compra." />
      <div className="flex flex-col gap-3">
        <label className="relative">
          <span className="sr-only">Buscar cliente</span>
          <SearchIcon
            aria-hidden="true"
            className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground"
          />
          <Input
            type="search"
            value={q}
            placeholder="Nombre o celular"
            onChange={(e) => cambiar("q", e.target.value)}
            className="h-10 bg-white pl-9"
          />
        </label>
        <Pildoras
          etiqueta="Ordenar por"
          opciones={ORDENES}
          valor={orden}
          onCambiar={(v) => cambiar("orden", v === "ULTIMO_PEDIDO" ? null : v)}
        />
        <div className="flex items-center gap-2">
          <Checkbox
            id="dormidos"
            checked={dormidos}
            onCheckedChange={(v) => cambiar("dormidos", v === true ? "1" : null)}
          />
          <Label htmlFor="dormidos">Solo los que dejaron de pedir (buen momento para escribirles)</Label>
        </div>
      </div>

      {clientes.isPending ? (
        <Skeleton className="h-64 rounded-2xl" />
      ) : clientes.isError ? (
        <Vacio>{mensajeDeError(clientes.error)}</Vacio>
      ) : lista.length === 0 ? (
        <Vacio>{q || dormidos ? "No hay clientes con ese filtro." : "Todavía no hay clientes."}</Vacio>
      ) : (
        <ul className="flex flex-col gap-2">
          {lista.map((c) => (
            <li key={c.id}>
              <Link
                to={`/admin/clientes/${c.id}`}
                className="flex flex-wrap items-center gap-x-4 gap-y-1 rounded-2xl border border-borde bg-white p-3 no-underline hover:border-verde-300"
              >
                <div className="min-w-0 flex-1">
                  <p className="flex items-center gap-2 font-semibold text-verde-900">
                    <span className="truncate">{c.nombre}</span>
                    <span className="shrink-0 rounded-full bg-muted px-2 text-xs font-semibold text-texto">
                      {c.tieneCuenta ? "Registrado" : "Invitado"}
                    </span>
                    {c.metricas.dormido && (
                      <MoonIcon aria-label="Dejó de pedir" className="size-4 shrink-0 text-arandano" />
                    )}
                  </p>
                  <p className="text-sm text-muted-foreground">
                    {celularVisible(c.telefono)}
                    {c.distrito ? ` · ${c.distrito}` : ""}
                  </p>
                </div>
                <dl className="grid grid-cols-4 gap-3 text-right text-xs sm:text-sm">
                  <Metrica titulo="Pedidos" valor={String(c.metricas.pedidosEntregados)} />
                  <Metrica titulo="Gastado" valor={soles(c.metricas.totalGastado)} />
                  <Metrica titulo="Frecuencia" valor={textoFrecuencia(c.metricas)} />
                  <Metrica titulo="Último" valor={c.ultimoPedidoEn ? fecha(c.ultimoPedidoEn) : "—"} />
                </dl>
              </Link>
            </li>
          ))}
        </ul>
      )}
      {clientes.hasNextPage && (
        <Button variant="secondary" className="self-center" onClick={() => void clientes.fetchNextPage()}>
          Ver más
        </Button>
      )}
    </div>
  )
}

function Metrica({ titulo, valor }: { titulo: string; valor: string }) {
  return (
    <div>
      <dt className="text-muted-foreground">{titulo}</dt>
      <dd className="font-semibold whitespace-nowrap tabular-nums">{valor}</dd>
    </div>
  )
}
