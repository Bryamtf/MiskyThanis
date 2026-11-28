import { useInfiniteQuery, useQuery } from "@tanstack/react-query"
import { SearchIcon } from "lucide-react"
import { useSearchParams } from "react-router"

import { consultaCategorias, consultaProductos } from "@/api/catalogo"
import { mensajeDeError } from "@/api/errores"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Skeleton } from "@/components/ui/skeleton"
import { useRetrasado } from "@/hooks/useRetrasado"
import { cn } from "@/lib/utils"
import { TarjetaProducto } from "@/paginas/tienda/catalogo/TarjetaProducto"

/**
 * Catálogo con categorías y buscador. Los filtros viven en la URL (?categoria=&q=), así
 * se pueden compartir y sobreviven al volver atrás desde un producto.
 */
export function Catalogo() {
  const [parametros, setParametros] = useSearchParams()
  const categoria = parametros.get("categoria")
  const busqueda = parametros.get("q") ?? ""
  // Se busca cuando la persona deja de escribir, no con cada letra.
  const busquedaDiferida = useRetrasado(busqueda)

  const categorias = useQuery(consultaCategorias)
  const productos = useInfiniteQuery(consultaProductos(categoria, busquedaDiferida))
  const lista = productos.data?.pages.flatMap((pagina) => pagina.contenido) ?? []

  function cambiar(clave: "categoria" | "q", valor: string | null) {
    setParametros(
      (actuales) => {
        const nuevos = new URLSearchParams(actuales)
        if (valor) nuevos.set(clave, valor)
        else nuevos.delete(clave)
        return nuevos
      },
      { replace: true, preventScrollReset: true },
    )
  }

  return (
    <section id="catalogo" aria-labelledby="titulo-catalogo" className="flex scroll-mt-20 flex-col gap-5">
      <div>
        <h2 id="titulo-catalogo" className="text-3xl font-semibold">
          Nuestro catálogo
        </h2>
        <p className="text-muted-foreground">Elige la presentación y agrégala a tu pedido.</p>
      </div>

      <div className="flex flex-col gap-3">
        <label className="relative block">
          <span className="sr-only">Buscar productos</span>
          <SearchIcon
            aria-hidden="true"
            className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground"
          />
          <Input
            type="search"
            placeholder="Buscar por producto o sabor"
            value={busqueda}
            onChange={(evento) => cambiar("q", evento.target.value)}
            className="h-11 bg-white pl-9 text-base"
          />
        </label>

        <div className="-mx-4 flex gap-2 overflow-x-auto px-4 pb-1" role="group" aria-label="Categorías">
          <BotonCategoria activa={!categoria} onClick={() => cambiar("categoria", null)}>
            Todos
          </BotonCategoria>
          {categorias.data?.map((c) => (
            <BotonCategoria key={c.id} activa={categoria === c.slug} onClick={() => cambiar("categoria", c.slug)}>
              {c.nombre}
            </BotonCategoria>
          ))}
        </div>
      </div>

      {productos.isPending ? (
        <Rejilla>
          {Array.from({ length: 6 }, (_, i) => (
            <Skeleton key={i} className="aspect-[3/4] rounded-2xl" />
          ))}
        </Rejilla>
      ) : productos.isError ? (
        <div className="flex flex-col items-center gap-3 py-10 text-center">
          <p className="text-muted-foreground">{mensajeDeError(productos.error)}</p>
          <Button variant="secondary" onClick={() => void productos.refetch()}>
            Reintentar
          </Button>
        </div>
      ) : lista.length === 0 ? (
        <p className="py-10 text-center text-muted-foreground">
          No encontramos productos con esa búsqueda. Prueba con otro sabor o categoría.
        </p>
      ) : (
        <>
          <Rejilla>
            {lista.map((producto) => (
              <TarjetaProducto key={producto.id} producto={producto} />
            ))}
          </Rejilla>
          {productos.hasNextPage && (
            <Button
              variant="secondary"
              className="h-11 self-center"
              disabled={productos.isFetchingNextPage}
              onClick={() => void productos.fetchNextPage()}
            >
              {productos.isFetchingNextPage ? "Cargando…" : "Ver más productos"}
            </Button>
          )}
        </>
      )}
    </section>
  )
}

function Rejilla({ children }: { children: React.ReactNode }) {
  return <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 sm:gap-4 lg:grid-cols-4">{children}</div>
}

function BotonCategoria({
  activa,
  onClick,
  children,
}: {
  activa: boolean
  onClick: () => void
  children: React.ReactNode
}) {
  return (
    <button
      type="button"
      aria-pressed={activa}
      onClick={onClick}
      className={cn(
        "min-h-10 shrink-0 rounded-full border px-4 text-sm font-semibold transition-colors",
        activa
          ? "border-primary bg-primary text-primary-foreground"
          : "border-borde bg-white text-texto hover:bg-verde-100",
      )}
    >
      {children}
    </button>
  )
}
