import { beforeEach, describe, expect, it } from "vitest"

import type { MiPedidoDetalle } from "@/api/tipos"
import { useCarrito } from "@/estado/carrito"
import { volverAPedir } from "@/paginas/cuenta/volverAPedir"
import { simularApi } from "@/pruebas/utilidades"

const DETALLE = {
  pedido: {
    items: [
      { varianteId: 1, producto: "Yogurt de fresa", variante: "1 L", precioUnitario: 15, cantidad: 2, subtotal: 30 },
      { varianteId: 2, producto: "Pack surtido", variante: "", precioUnitario: 27, cantidad: 1, subtotal: 27 },
    ],
  },
} as unknown as MiPedidoDetalle

function validado(varianteId: number, extra: Record<string, unknown>) {
  return {
    varianteId,
    productoId: 1,
    producto: "Yogurt de fresa",
    slug: "fresa",
    variante: "1 L",
    miniatura: null,
    precioUnitario: 16,
    cantidad: 2,
    subtotal: 32,
    disponibilidad: "DISPONIBLE",
    problemas: [],
    ...extra,
  }
}

beforeEach(() => useCarrito.setState({ items: [] }))

describe("volver a pedir", () => {
  it("agrega con el precio de hoy y salta lo que ya no se vende", async () => {
    simularApi((clave) =>
      clave === "POST /carrito/validar"
        ? Response.json({
            items: [
              validado(1, {}),
              validado(2, {
                producto: null,
                precioUnitario: null,
                subtotal: null,
                problemas: ["NO_DISPONIBLE"],
              }),
            ],
          })
        : undefined,
    )

    const resultado = await volverAPedir(DETALLE)

    expect(resultado).toEqual({ agregados: 1, omitidos: ["Pack surtido"] })
    expect(useCarrito.getState().items).toEqual([
      expect.objectContaining({ varianteId: 1, cantidad: 2, precio: 16 }), // S/ 16 hoy, no los S/ 15 de antes
    ])
  })

  it("agrega aunque falte stock: el carrito lo marca y el cliente ajusta", async () => {
    simularApi(() => Response.json({ items: [validado(1, { problemas: ["STOCK_INSUFICIENTE"] })] }))

    const resultado = await volverAPedir({
      pedido: { items: [DETALLE.pedido.items[0]] },
    } as unknown as MiPedidoDetalle)

    expect(resultado.agregados).toBe(1)
    expect(useCarrito.getState().items).toHaveLength(1)
  })
})
