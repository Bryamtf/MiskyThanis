import { describe, expect, it } from "vitest"

import { destinoSeguro, enlaceIngresar } from "@/lib/volver"

describe("a dónde volver después del login", () => {
  it("acepta rutas de la tienda", () => {
    expect(destinoSeguro("/checkout")).toBe("/checkout")
    expect(destinoSeguro("/seguimiento/abc?x=1")).toBe("/seguimiento/abc?x=1")
  })

  it.each(["https://sitio-falso.com", "//sitio-falso.com", "/\\sitio-falso.com", "javascript:alert(1)", ""])(
    "no deja salir de la tienda con %s",
    (valor) => {
      expect(destinoSeguro(valor)).toBe("/cuenta")
    },
  )

  it("arma el enlace al login", () => {
    expect(enlaceIngresar("/checkout")).toBe("/ingresar?volver=%2Fcheckout")
    expect(enlaceIngresar()).toBe("/ingresar")
  })
})
