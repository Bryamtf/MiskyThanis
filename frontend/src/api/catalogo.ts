import { infiniteQueryOptions, queryOptions } from "@tanstack/react-query"

import { api } from "@/api/cliente"
import type { CategoriaPublica, PaginaProductos, ProductoDetalle } from "@/api/tipos"

/** Productos por página en el catálogo ("Ver más" trae la siguiente). */
export const TAMANO_PAGINA = 12

export const consultaCategorias = queryOptions({
  queryKey: ["catalogo", "categorias"],
  queryFn: ({ signal }) => api.get<CategoriaPublica[]>("/catalogo/categorias", { senal: signal }),
  staleTime: 5 * 60_000,
})

/** Catálogo filtrado por categoría (slug) y búsqueda. Los destacados salen primero. */
export function consultaProductos(categoria: string | null, busqueda: string) {
  return infiniteQueryOptions({
    queryKey: ["catalogo", "productos", { categoria, busqueda }],
    queryFn: ({ pageParam, signal }) =>
      api.get<PaginaProductos>("/catalogo/productos", {
        consulta: { categoria, q: busqueda.trim(), page: pageParam, size: TAMANO_PAGINA },
        senal: signal,
      }),
    initialPageParam: 0,
    getNextPageParam: (ultima) => (ultima.pagina + 1 < ultima.totalPaginas ? ultima.pagina + 1 : undefined),
  })
}

export function consultaProducto(slug: string) {
  return queryOptions({
    queryKey: ["catalogo", "producto", slug],
    queryFn: ({ signal }) =>
      api.get<ProductoDetalle>(`/catalogo/productos/${encodeURIComponent(slug)}`, { senal: signal }),
  })
}
