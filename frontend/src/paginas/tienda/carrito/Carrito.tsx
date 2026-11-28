import { useQuery } from "@tanstack/react-query"
import { ShoppingBagIcon, Trash2Icon, TruckIcon } from "lucide-react"
import { useEffect } from "react"
import { Link, useNavigate } from "react-router"

import { mensajeDeError } from "@/api/errores"
import { consultaCarritoValidado } from "@/api/pedidos"
import type { CarritoValidado, ItemValidado, ProblemaItem } from "@/api/tipos"
import { ImagenProducto } from "@/components/tienda/ImagenProducto"
import { SelectorCantidad } from "@/components/tienda/SelectorCantidad"
import { Button } from "@/components/ui/button"
import { lineasDelCarrito, MAX_UNIDADES, useCarrito, type ItemCarrito } from "@/estado/carrito"
import { proximaApertura, soles } from "@/lib/formato"

const TEXTO_PROBLEMA: Record<ProblemaItem, string> = {
  NO_DISPONIBLE: "Ya no está disponible. Quítalo para continuar.",
  STOCK_INSUFICIENTE: "No tenemos stock para esa cantidad. Prueba con menos unidades.",
  CANTIDAD_MAXIMA: `Puedes pedir hasta ${MAX_UNIDADES} unidades de cada producto.`,
}

export function Carrito() {
  const items = useCarrito((estado) => estado.items)
  const validacion = useQuery(consultaCarritoValidado(lineasDelCarrito(items)))
  useSincronizarPrecios(validacion.data)

  if (items.length === 0) {
    return (
      <section className="flex flex-col items-center gap-4 py-16 text-center">
        <ShoppingBagIcon aria-hidden="true" className="size-12 text-verde-300" />
        <h1 className="text-3xl font-semibold">Tu pedido está vacío</h1>
        <p className="text-muted-foreground">Agrega tus yogures favoritos desde el catálogo.</p>
        <Button asChild className="h-11">
          <Link to="/#catalogo">Ver catálogo</Link>
        </Button>
      </section>
    )
  }

  const porVariante = new Map(validacion.data?.items.map((i) => [i.varianteId, i]))
  return (
    <div className="grid gap-8 lg:grid-cols-[1fr_22rem]">
      <section aria-labelledby="titulo-carrito" className="flex flex-col gap-4">
        <h1 id="titulo-carrito" className="text-3xl font-semibold">
          Tu pedido
        </h1>
        <ul className="flex flex-col gap-3">
          {items.map((item) => (
            <LineaPedido key={item.varianteId} item={item} validado={porVariante.get(item.varianteId)} />
          ))}
        </ul>
        <Link to="/#catalogo" className="self-start font-semibold">
          + Agregar más productos
        </Link>
      </section>

      <ResumenPedido validacion={validacion.data} error={validacion.error} cargando={validacion.isFetching} />
    </div>
  )
}

function LineaPedido({ item, validado }: { item: ItemCarrito; validado: ItemValidado | undefined }) {
  const cambiarCantidad = useCarrito((estado) => estado.cambiarCantidad)
  const quitar = useCarrito((estado) => estado.quitar)
  const nombre = validado?.producto ?? item.producto
  const variante = validado?.variante ?? item.variante
  const etiqueta = [nombre, variante].filter(Boolean).join(" ")
  const problemas = validado?.problemas ?? []

  return (
    <li className="flex gap-3 rounded-2xl border border-borde bg-white p-3">
      <Link to={`/producto/${item.slug}`} className="w-20 shrink-0 sm:w-24">
        <ImagenProducto url={validado?.miniatura ?? item.miniatura} nombre={nombre} />
      </Link>
      <div className="flex min-w-0 flex-1 flex-col gap-1">
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0">
            <p className="font-bold text-verde-900">{nombre}</p>
            {variante && <p className="text-sm text-muted-foreground">{variante}</p>}
          </div>
          <Button
            variant="ghost"
            size="icon"
            className="size-10 shrink-0"
            aria-label={`Quitar ${etiqueta}`}
            onClick={() => quitar(item.varianteId)}
          >
            <Trash2Icon aria-hidden="true" />
          </Button>
        </div>
        {problemas.map((problema) => (
          <p key={problema} role="alert" className="text-sm font-semibold text-fresa">
            {TEXTO_PROBLEMA[problema]}
          </p>
        ))}
        <div className="mt-auto flex flex-wrap items-center justify-between gap-2">
          <SelectorCantidad
            valor={item.cantidad}
            minimo={1}
            etiqueta={etiqueta}
            onCambiar={(cantidad) => cambiarCantidad(item.varianteId, cantidad)}
          />
          <p className="font-bold tabular-nums">{soles(validado?.subtotal ?? item.precio * item.cantidad)}</p>
        </div>
      </div>
    </li>
  )
}

function ResumenPedido({
  validacion,
  error,
  cargando,
}: {
  validacion: CarritoValidado | undefined
  error: unknown
  cargando: boolean
}) {
  const navegar = useNavigate()
  const conProblemas = validacion?.items.some((i) => i.problemas.length > 0) ?? false

  return (
    <aside
      aria-label="Resumen del pedido"
      className="flex h-fit flex-col gap-4 rounded-2xl border border-borde bg-white p-5 lg:sticky lg:top-20"
    >
      <h2 className="text-xl font-semibold">Resumen</h2>
      <dl className="flex flex-col gap-2 text-sm">
        <div className="flex justify-between">
          <dt>Subtotal</dt>
          <dd className="tabular-nums">{validacion ? soles(validacion.subtotal) : "…"}</dd>
        </div>
        <div className="flex justify-between gap-3">
          <dt className="flex items-center gap-1.5">
            <TruckIcon aria-hidden="true" className="size-4" /> Delivery
          </dt>
          <dd className="text-right text-muted-foreground">Se coordina por WhatsApp</dd>
        </div>
        <div className="flex justify-between border-t border-borde pt-2 text-base font-bold">
          <dt>Total</dt>
          <dd className="tabular-nums">{validacion ? soles(validacion.total) : "…"}</dd>
        </div>
      </dl>

      {error ? (
        <p role="alert" className="text-sm text-fresa">
          {mensajeDeError(error)}
        </p>
      ) : null}
      {validacion && !validacion.tiendaAbierta && (
        <p className="rounded-lg bg-mango/15 p-3 text-sm">
          La tienda está cerrada.
          {validacion.proximaApertura ? ` Abrimos ${proximaApertura(validacion.proximaApertura)}.` : ""} Tu pedido queda
          guardado aquí.
        </p>
      )}
      {validacion && !validacion.cumplePedidoMinimo && (
        <p className="rounded-lg bg-mango/15 p-3 text-sm">
          El pedido mínimo es {soles(validacion.pedidoMinimo)}. Te faltan{" "}
          {soles(Number(validacion.pedidoMinimo) - Number(validacion.total))}.
        </p>
      )}
      {conProblemas && <p className="text-sm font-semibold text-fresa">Revisa los productos marcados.</p>}

      <Button className="h-12" disabled={!validacion?.valido || cargando} onClick={() => navegar("/checkout")}>
        Continuar con mis datos
      </Button>
    </aside>
  )
}

/**
 * Si el backend devolvió otros precios o nombres, actualiza la copia guardada en el
 * carrito (la usa la barra de abajo para mostrar el total).
 */
function useSincronizarPrecios(validacion: CarritoValidado | undefined) {
  useEffect(() => {
    if (!validacion) return
    const actuales = useCarrito.getState().items
    const porVariante = new Map(validacion.items.map((i) => [i.varianteId, i]))
    const cambiaron = actuales.some((item) => {
      const v = porVariante.get(item.varianteId)
      return v?.precioUnitario != null && Number(v.precioUnitario) !== item.precio
    })
    if (!cambiaron) return
    useCarrito.setState({
      items: actuales.map((item) => {
        const v = porVariante.get(item.varianteId)
        return v?.precioUnitario != null
          ? { ...item, precio: Number(v.precioUnitario), producto: v.producto ?? item.producto }
          : item
      }),
    })
  }, [validacion])
}
