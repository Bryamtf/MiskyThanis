import { ShoppingBagIcon } from "lucide-react"
import { Link, useLocation } from "react-router"

import { unidadesEnCarrito, useCarrito } from "@/estado/carrito"
import { soles } from "@/lib/formato"

/** Rutas donde la barra estorba (ya se está viendo el pedido). */
const SIN_BARRA = ["/carrito", "/checkout", "/pedido-enviado", "/seguimiento"]

/**
 * Barra fija abajo en el celular con el total del carrito (docs, sección 9). El total es
 * el aproximado con los precios guardados; el real se calcula al abrir el carrito.
 */
export function BarraCarrito() {
  const items = useCarrito((estado) => estado.items)
  const { pathname } = useLocation()
  if (items.length === 0 || SIN_BARRA.some((ruta) => pathname.startsWith(ruta))) return null

  const unidades = unidadesEnCarrito(items)
  const total = items.reduce((suma, i) => suma + i.precio * i.cantidad, 0)
  return (
    <div className="fixed inset-x-0 bottom-0 z-40 border-t border-borde bg-white/95 px-4 py-3 backdrop-blur sm:hidden">
      <Link
        to="/carrito"
        className="flex min-h-12 items-center justify-between rounded-full bg-primary px-5 font-semibold text-primary-foreground no-underline"
      >
        <span className="flex items-center gap-2">
          <ShoppingBagIcon aria-hidden="true" className="size-5" />
          Ver pedido · {unidades} {unidades === 1 ? "producto" : "productos"}
        </span>
        <span className="tabular-nums">{soles(total)}</span>
      </Link>
    </div>
  )
}
