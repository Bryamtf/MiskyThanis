import { useInfiniteQuery, useQuery } from "@tanstack/react-query"
import { AlertTriangleIcon, PlusIcon, SearchIcon } from "lucide-react"
import { useState } from "react"
import { Link } from "react-router"

import { consultaLista, consultaProductosAdmin } from "@/api/admin"
import { mensajeDeError } from "@/api/errores"
import { ImagenProducto } from "@/components/tienda/ImagenProducto"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Skeleton } from "@/components/ui/skeleton"
import { useRetrasado } from "@/hooks/useRetrasado"
import { Encabezado, Vacio } from "@/paginas/admin/componentes"

export function Productos() {
  const [q, setQ] = useState("")
  const [categoriaId, setCategoriaId] = useState<number | null>(null)
  const qRetrasado = useRetrasado(q)
  const categorias = useQuery(consultaLista("categorias"))
  const productos = useInfiniteQuery(consultaProductosAdmin(qRetrasado.trim(), categoriaId))
  const lista = productos.data?.pages.flatMap((p) => p.contenido) ?? []

  return (
    <div className="flex flex-col gap-4">
      <Encabezado
        titulo="Productos"
        subtitulo="Catálogo, variantes y precios."
        acciones={
          <Button asChild>
            <Link to="/admin/productos/nuevo">
              <PlusIcon aria-hidden="true" /> Nuevo producto
            </Link>
          </Button>
        }
      />
      <div className="flex flex-wrap gap-3">
        <label className="relative min-w-56 flex-1">
          <span className="sr-only">Buscar producto</span>
          <SearchIcon
            aria-hidden="true"
            className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground"
          />
          <Input
            type="search"
            value={q}
            placeholder="Buscar producto"
            onChange={(e) => setQ(e.target.value)}
            className="h-10 bg-white pl-9"
          />
        </label>
        <label className="flex items-center gap-2 text-sm">
          <span className="font-semibold">Categoría</span>
          <select
            value={categoriaId ?? ""}
            onChange={(e) => setCategoriaId(e.target.value ? Number(e.target.value) : null)}
            className="h-10 rounded-md border border-input bg-white px-3"
          >
            <option value="">Todas</option>
            {categorias.data?.map((c) => (
              <option key={c.id} value={c.id}>
                {c.nombre}
              </option>
            ))}
          </select>
        </label>
      </div>

      {productos.isPending ? (
        <Skeleton className="h-64 rounded-2xl" />
      ) : productos.isError ? (
        <Vacio>{mensajeDeError(productos.error)}</Vacio>
      ) : lista.length === 0 ? (
        <Vacio>
          {q || categoriaId ? "No hay productos con ese filtro." : "Todavía no hay productos. Crea el primero."}
        </Vacio>
      ) : (
        <ul className="grid gap-2 sm:grid-cols-2">
          {lista.map((p) => (
            <li key={p.id}>
              <Link
                to={`/admin/productos/${p.id}`}
                className="flex items-center gap-3 rounded-2xl border border-borde bg-white p-3 no-underline hover:border-verde-300"
              >
                <ImagenProducto url={p.miniatura} nombre={p.nombre} className="size-16 shrink-0 text-2xl" />
                <div className="min-w-0 flex-1">
                  <p className="truncate font-semibold text-verde-900">{p.nombre}</p>
                  <p className="text-sm text-muted-foreground">
                    {p.categoria} · {p.variantes} {p.variantes === 1 ? "variante" : "variantes"} · stock {p.stockTotal}
                  </p>
                  <div className="flex flex-wrap gap-1 pt-0.5 text-xs font-semibold">
                    {!p.activo && <span className="rounded-full bg-muted px-2">Oculto</span>}
                    {p.destacado && <span className="rounded-full bg-verde-100 px-2 text-verde-900">Destacado</span>}
                    {p.conStockBajo && (
                      <span className="inline-flex items-center gap-1 rounded-full bg-mango/20 px-2">
                        <AlertTriangleIcon aria-hidden="true" className="size-3" /> Stock bajo
                      </span>
                    )}
                  </div>
                </div>
              </Link>
            </li>
          ))}
        </ul>
      )}
      {productos.hasNextPage && (
        <Button variant="secondary" className="self-center" onClick={() => void productos.fetchNextPage()}>
          Ver más
        </Button>
      )}
    </div>
  )
}
