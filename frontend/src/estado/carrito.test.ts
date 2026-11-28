import { beforeEach, describe, expect, it } from "vitest"

import { lineasDelCarrito, MAX_PRODUCTOS, MAX_UNIDADES, unidadesEnCarrito, useCarrito } from "@/estado/carrito"

const fresa = {
  varianteId: 1,
  producto: "Yogurt de fresa",
  variante: "1 L",
  precio: 15,
  slug: "fresa",
  miniatura: null,
}
const natural = { ...fresa, varianteId: 2, producto: "Yogurt natural", precio: 5 }

beforeEach(() => {
  localStorage.clear()
  useCarrito.setState({ items: [] })
})

describe("carrito", () => {
  it("suma unidades de la misma variante en una sola línea", () => {
    useCarrito.getState().agregar(fresa)
    useCarrito.getState().agregar(fresa, 2)
    useCarrito.getState().agregar(natural)

    expect(useCarrito.getState().items).toHaveLength(2)
    expect(unidadesEnCarrito(useCarrito.getState().items)).toBe(4)
    expect(lineasDelCarrito(useCarrito.getState().items)).toEqual([
      { varianteId: 1, cantidad: 3 },
      { varianteId: 2, cantidad: 1 },
    ])
  })

  it(`no pasa de ${MAX_UNIDADES} unidades por variante`, () => {
    expect(useCarrito.getState().agregar(fresa, 8)).toBe(true)
    expect(useCarrito.getState().agregar(fresa, 5)).toBe(true) // llega a 10
    expect(useCarrito.getState().agregar(fresa)).toBe(false) // ya está en el tope

    useCarrito.getState().cambiarCantidad(1, 25)
    expect(useCarrito.getState().items[0].cantidad).toBe(MAX_UNIDADES)
  })

  it(`no acepta más de ${MAX_PRODUCTOS} productos distintos`, () => {
    for (let id = 1; id <= MAX_PRODUCTOS; id++) useCarrito.getState().agregar({ ...fresa, varianteId: id })
    expect(useCarrito.getState().agregar({ ...fresa, varianteId: 999 })).toBe(false)
    expect(useCarrito.getState().items).toHaveLength(MAX_PRODUCTOS)
  })

  it("con cantidad 0 quita la línea", () => {
    useCarrito.getState().agregar(fresa, 2)
    useCarrito.getState().cambiarCantidad(1, 0)
    expect(useCarrito.getState().items).toEqual([])
  })

  it("se guarda en el navegador para cuando el cliente vuelva", () => {
    useCarrito.getState().agregar(fresa, 2)
    const guardado = JSON.parse(localStorage.getItem("misky-carrito")!)
    expect(guardado.state.items[0]).toMatchObject({ varianteId: 1, cantidad: 2 })
  })
})
