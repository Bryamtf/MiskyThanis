import { api } from "@/api/cliente"
import type { CarritoValidado, MiPedidoDetalle } from "@/api/tipos"
import { useCarrito } from "@/estado/carrito"

export interface ResultadoVolverAPedir {
  agregados: number
  /** Productos que ya no se venden y no se agregaron. */
  omitidos: string[]
}

/**
 * Pone en el carrito los productos de un pedido anterior, con los precios de hoy. Los que
 * ya no se venden se saltan y se avisan; los que no tienen stock suficiente se agregan
 * igual: el carrito lo marca y el cliente ajusta la cantidad.
 */
export async function volverAPedir(detalle: MiPedidoDetalle): Promise<ResultadoVolverAPedir> {
  const items = detalle.pedido.items
  const validado = await api.post<CarritoValidado>("/carrito/validar", {
    items: items.map((i) => ({ varianteId: i.varianteId, cantidad: i.cantidad })),
  })
  const porVariante = new Map(validado.items.map((i) => [i.varianteId, i]))
  const carrito = useCarrito.getState()

  let agregados = 0
  const omitidos: string[] = []
  for (const item of items) {
    const actual = porVariante.get(item.varianteId)
    const nombre = [item.producto, item.variante].filter(Boolean).join(" ")
    if (!actual || actual.problemas.includes("NO_DISPONIBLE") || actual.precioUnitario === null) {
      omitidos.push(nombre)
      continue
    }
    const agregado = carrito.agregar(
      {
        varianteId: item.varianteId,
        producto: actual.producto ?? item.producto,
        variante: actual.variante ?? item.variante,
        precio: Number(actual.precioUnitario),
        slug: actual.slug ?? "",
        miniatura: actual.miniatura,
      },
      item.cantidad,
    )
    if (agregado) agregados++
  }
  return { agregados, omitidos }
}
