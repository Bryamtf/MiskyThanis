import { Link } from "react-router"
import { toast } from "sonner"

import type { ProductoTarjeta } from "@/api/tipos"
import { EtiquetaDisponibilidad, EtiquetaNuevo } from "@/components/tienda/EtiquetaDisponibilidad"
import { ImagenProducto } from "@/components/tienda/ImagenProducto"
import { SelectorCantidad } from "@/components/tienda/SelectorCantidad"
import { Button } from "@/components/ui/button"
import { MAX_UNIDADES, useCarrito } from "@/estado/carrito"
import { soles } from "@/lib/formato"

/**
 * Tarjeta del catálogo. Con una sola variante se agrega desde aquí; con varias, "Elegir"
 * lleva a la página del producto para escoger sabor y presentación.
 */
export function TarjetaProducto({ producto }: { producto: ProductoTarjeta }) {
  const enCarrito = useCarrito((estado) =>
    producto.varianteUnicaId === null
      ? 0
      : (estado.items.find((i) => i.varianteId === producto.varianteUnicaId)?.cantidad ?? 0),
  )
  const agregar = useCarrito((estado) => estado.agregar)
  const cambiarCantidad = useCarrito((estado) => estado.cambiarCantidad)

  const agotado = producto.disponibilidad === "AGOTADO"
  const enlace = `/producto/${producto.slug}`
  const precio = producto.precioUnico ? soles(producto.precioDesde) : `Desde ${soles(producto.precioDesde)}`

  function agregarUnica() {
    if (producto.varianteUnicaId === null) return
    agregar({
      varianteId: producto.varianteUnicaId,
      producto: producto.nombre,
      variante: "",
      precio: Number(producto.precioDesde),
      slug: producto.slug,
      miniatura: producto.imagen?.miniatura ?? null,
    })
    toast.success(`${producto.nombre} en tu pedido`)
  }

  return (
    <article className="flex flex-col gap-3 rounded-2xl border border-borde bg-white p-3">
      <Link to={enlace} className="relative block" aria-label={`Ver ${producto.nombre}`}>
        <ImagenProducto url={producto.imagen?.miniatura} nombre={producto.nombre} />
        <div className="absolute top-2 left-2 flex gap-1">
          {producto.nuevo && !agotado && <EtiquetaNuevo />}
          <EtiquetaDisponibilidad valor={producto.disponibilidad} />
        </div>
      </Link>

      <div className="flex flex-1 flex-col gap-1">
        <h3 className="text-lg leading-tight font-semibold">
          <Link to={enlace} className="text-verde-900 no-underline hover:underline">
            {producto.nombre}
          </Link>
        </h3>
        <p className="text-sm text-muted-foreground">{producto.categoria.nombre}</p>
        <p className="mt-auto pt-1 font-bold text-texto tabular-nums">{precio}</p>
      </div>

      {agotado ? (
        <Button variant="secondary" disabled className="h-11">
          Sin stock
        </Button>
      ) : producto.varianteUnicaId === null ? (
        <Button asChild variant="secondary" className="h-11">
          <Link to={enlace}>Elegir</Link>
        </Button>
      ) : enCarrito === 0 ? (
        <Button className="h-11" onClick={agregarUnica}>
          Agregar
        </Button>
      ) : (
        <SelectorCantidad
          className="self-center"
          valor={enCarrito}
          minimo={0}
          maximo={MAX_UNIDADES}
          etiqueta={producto.nombre}
          onCambiar={(cantidad) => cambiarCantidad(producto.varianteUnicaId!, cantidad)}
        />
      )}
    </article>
  )
}
