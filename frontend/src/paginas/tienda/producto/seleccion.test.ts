import { describe, expect, it } from "vitest"

import type { VariantePublica } from "@/api/tipos"
import { elegir, presentacionesPara, sabores, variantePorDefecto } from "@/paginas/tienda/producto/seleccion"

const FRESA = { id: 10, nombre: "Fresa", slug: "fresa" }
const MANGO = { id: 11, nombre: "Mango", slug: "mango" }
const LITRO = { id: 20, nombre: "1 L" }
const MEDIO = { id: 21, nombre: "500 ml" }

function variante(
  id: number,
  sabor: typeof FRESA | null,
  presentacion: typeof LITRO | null,
  disponibilidad: VariantePublica["disponibilidad"] = "DISPONIBLE",
): VariantePublica {
  return { id, sabor, presentacion, descripcion: "", precio: 10, disponibilidad }
}

// Fresa viene en 500 ml y 1 L; mango solo en 1 L.
const VARIANTES = [variante(1, FRESA, MEDIO, "AGOTADO"), variante(2, FRESA, LITRO), variante(3, MANGO, LITRO)]

describe("elegir sabor y presentación", () => {
  it("lista sabores y, para cada sabor, sus presentaciones", () => {
    expect(sabores(VARIANTES).map((s) => s.nombre)).toEqual(["Fresa", "Mango"])
    expect(presentacionesPara(VARIANTES, FRESA.id).map((p) => p.nombre)).toEqual(["500 ml", "1 L"])
    expect(presentacionesPara(VARIANTES, MANGO.id).map((p) => p.nombre)).toEqual(["1 L"])
  })

  it("empieza por la primera variante que se puede comprar", () => {
    expect(variantePorDefecto(VARIANTES)?.id).toBe(2)
    expect(variantePorDefecto([variante(9, null, null, "AGOTADO")])?.id).toBe(9)
  })

  it("encuentra la combinación exacta", () => {
    expect(elegir(VARIANTES, FRESA.id, MEDIO.id)?.id).toBe(1)
    expect(elegir(VARIANTES, MANGO.id, LITRO.id)?.id).toBe(3)
  })

  it("al cambiar a un sabor sin esa presentación, se queda con el sabor", () => {
    // Mango no viene en 500 ml: se elige mango 1 L.
    expect(elegir(VARIANTES, MANGO.id, MEDIO.id)?.id).toBe(3)
  })

  it("funciona con productos sin sabor", () => {
    const sinSabor = [variante(5, null, MEDIO), variante(6, null, LITRO)]
    expect(sabores(sinSabor)).toEqual([])
    expect(presentacionesPara(sinSabor, null)).toHaveLength(2)
    expect(elegir(sinSabor, null, LITRO.id)?.id).toBe(6)
  })
})
