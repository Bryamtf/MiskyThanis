import { useQuery } from "@tanstack/react-query"
import { AlertTriangleIcon } from "lucide-react"
import { Link } from "react-router"

import { consultaDashboard } from "@/api/admin"
import { mensajeDeError } from "@/api/errores"
import type { VentaDia } from "@/api/tipos"
import { Button } from "@/components/ui/button"
import { Skeleton } from "@/components/ui/skeleton"
import { hora, soles } from "@/lib/formato"
import { Encabezado, Tarjeta, Vacio } from "@/paginas/admin/componentes"
import { InterruptorTienda } from "@/paginas/admin/InterruptorTienda"
import { BotonConfirmar } from "@/paginas/admin/pedidos/AccionesPedido"

/** Lo importante de hoy, de un vistazo (computadora y pestaña "Inicio" del celular). */
export function Resumen() {
  const resumen = useQuery(consultaDashboard)

  return (
    <div className="flex flex-col gap-5">
      <Encabezado titulo="Resumen" subtitulo="Lo importante de hoy, de un vistazo." />
      <Tarjeta titulo="Tienda">
        <InterruptorTienda />
      </Tarjeta>

      {resumen.isPending ? (
        <Skeleton className="h-64 rounded-2xl" />
      ) : resumen.isError ? (
        <Vacio>{mensajeDeError(resumen.error)}</Vacio>
      ) : (
        <>
          <dl className="grid grid-cols-2 gap-3 lg:grid-cols-4">
            <Cifra titulo="Pedidos de hoy" valor={String(resumen.data.pedidosHoy)} />
            <Cifra
              titulo="Por confirmar"
              valor={String(resumen.data.porConfirmar)}
              nota={`Se cancelan solos a las ${resumen.data.horasExpiracion} h`}
              destacar={resumen.data.porConfirmar > 0}
            />
            <Cifra titulo="En camino" valor={String(resumen.data.enCamino)} />
            <Cifra
              titulo="Ventas de la semana"
              valor={soles(resumen.data.ventasSemana)}
              nota={`${resumen.data.entregadosSemana} entregados`}
            />
          </dl>

          <div className="grid gap-5 lg:grid-cols-2">
            <Tarjeta
              titulo="Por confirmar"
              acciones={
                <Link to="/admin/pedidos?estado=PENDIENTE" className="text-sm font-semibold">
                  Ver todos
                </Link>
              }
            >
              {resumen.data.pendientes.length === 0 ? (
                <Vacio>No hay pedidos por confirmar. Todo al día.</Vacio>
              ) : (
                <ul className="flex flex-col divide-y divide-borde">
                  {resumen.data.pendientes.map((p) => (
                    <li key={p.id} className="flex flex-wrap items-center justify-between gap-2 py-2.5">
                      <Link to={`/admin/pedidos/${p.id}`} className="min-w-0 no-underline">
                        <p className="font-bold text-verde-900">
                          {p.codigo} · {soles(p.total)}
                        </p>
                        <p className="truncate text-sm text-muted-foreground">
                          {p.nombreContacto} · {p.distrito} · {hora(p.creadoEn)}
                        </p>
                        {p.stockSuficiente === false && (
                          <p className="flex items-center gap-1 text-xs font-semibold text-fresa">
                            <AlertTriangleIcon aria-hidden="true" className="size-3.5" /> Sin stock suficiente
                          </p>
                        )}
                      </Link>
                      <BotonConfirmar pedido={p} />
                    </li>
                  ))}
                </ul>
              )}
            </Tarjeta>

            <Tarjeta
              titulo="Ventas de la semana"
              acciones={<span className="text-xs text-muted-foreground">Entregados, en soles</span>}
            >
              <GraficoVentas dias={resumen.data.ventasPorDia} />
            </Tarjeta>

            <Tarjeta
              titulo="Stock bajo"
              acciones={
                <Link to="/admin/stock" className="text-sm font-semibold">
                  Ir a stock
                </Link>
              }
            >
              {resumen.data.stockBajo.length === 0 ? (
                <Vacio>Todo con stock suficiente.</Vacio>
              ) : (
                <ul className="flex flex-col divide-y divide-borde text-sm">
                  {resumen.data.stockBajo.map((s) => (
                    <li key={s.varianteId} className="flex items-center justify-between gap-2 py-2">
                      <span>
                        {s.producto}
                        {s.variante ? ` · ${s.variante}` : ""}
                      </span>
                      <span className={s.stock === 0 ? "font-bold text-fresa" : "font-bold"}>
                        {s.stock === 0 ? "Agotado" : `${s.stock} (mín. ${s.stockMinimo})`}
                      </span>
                    </li>
                  ))}
                </ul>
              )}
            </Tarjeta>

            <Tarjeta
              titulo="Sabores más vendidos"
              acciones={<span className="text-xs text-muted-foreground">Unidades, últimos 30 días</span>}
            >
              {resumen.data.saboresMasVendidos.length === 0 ? (
                <Vacio>Todavía no hay entregas en los últimos 30 días.</Vacio>
              ) : (
                <ol className="flex flex-col gap-2 text-sm">
                  {resumen.data.saboresMasVendidos.map((s, i) => {
                    const maximo = resumen.data.saboresMasVendidos[0].unidades
                    return (
                      <li key={s.sabor} className="flex items-center gap-3">
                        <span className="w-24 shrink-0 truncate font-semibold">
                          {i + 1}. {s.sabor}
                        </span>
                        <span
                          aria-hidden="true"
                          className="h-3 rounded-full bg-verde-300"
                          style={{ width: `${(s.unidades / maximo) * 100}%` }}
                        />
                        <span className="shrink-0 tabular-nums">{s.unidades}</span>
                      </li>
                    )
                  })}
                </ol>
              )}
            </Tarjeta>
          </div>
          <Button asChild variant="secondary" className="self-start sm:hidden">
            <Link to="/admin/pedidos">Ver todos los pedidos</Link>
          </Button>
        </>
      )}
    </div>
  )
}

function Cifra({
  titulo,
  valor,
  nota,
  destacar,
}: {
  titulo: string
  valor: string
  nota?: string
  destacar?: boolean
}) {
  return (
    <div
      className={
        destacar ? "rounded-2xl bg-primary p-4 text-primary-foreground" : "rounded-2xl border border-borde bg-white p-4"
      }
    >
      <dt className={destacar ? "text-sm" : "text-sm text-muted-foreground"}>{titulo}</dt>
      <dd className="text-2xl font-bold tabular-nums">{valor}</dd>
      {nota && <dd className={destacar ? "text-xs opacity-90" : "text-xs text-muted-foreground"}>{nota}</dd>}
    </div>
  )
}

/** Barras simples (7 días), sin librería de gráficos. La tabla oculta es para lectores de pantalla. */
export function GraficoVentas({ dias }: { dias: VentaDia[] }) {
  const maximo = Math.max(...dias.map((d) => Number(d.total)), 1)
  return (
    <div>
      <div aria-hidden="true" className="flex h-40 items-end gap-2">
        {dias.map((d) => (
          <div key={d.fecha} className="flex h-full flex-1 flex-col items-center justify-end gap-1">
            <span className="text-[10px] text-muted-foreground tabular-nums">
              {Number(d.total) > 0 ? Math.round(Number(d.total)) : ""}
            </span>
            <div
              className="w-full rounded-t-md bg-verde-500"
              style={{ height: `${Math.max((Number(d.total) / maximo) * 100, Number(d.total) > 0 ? 4 : 1)}%` }}
            />
            <span className="text-xs text-muted-foreground">{d.etiqueta.split(" ")[0]}</span>
          </div>
        ))}
      </div>
      <table className="sr-only">
        <caption>Ventas entregadas por día</caption>
        <tbody>
          {dias.map((d) => (
            <tr key={d.fecha}>
              <th scope="row">{d.etiqueta}</th>
              <td>
                {soles(d.total)}, {d.pedidos} pedidos
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
