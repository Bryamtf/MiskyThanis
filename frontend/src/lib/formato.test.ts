import { describe, expect, it } from "vitest"

import { celularVisible, fechaHora, normalizarCelular, proximaApertura, soles } from "@/lib/formato"

describe("soles", () => {
  it("muestra siempre dos decimales", () => {
    expect(soles(12.5)).toBe("S/ 12.50")
    expect(soles("7")).toBe("S/ 7.00")
    expect(soles(null)).toBe("S/ 0.00")
  })
})

describe("normalizarCelular", () => {
  it.each(["987654321", "987 654 321", "987-654-321", "51987654321", "+51 987 654 321"])("acepta %s", (texto) => {
    expect(normalizarCelular(texto)).toBe("+51987654321")
  })

  it.each(["87654321", "887654321", "1234", "", "+1 987654321"])("rechaza %s", (texto) => {
    expect(normalizarCelular(texto)).toBeNull()
  })

  it("muestra el celular en grupos de tres", () => {
    expect(celularVisible("+51987654321")).toBe("987 654 321")
  })
})

describe("fechas en hora de Lima", () => {
  it("convierte desde UTC (Lima es UTC−5)", () => {
    // 03:42 UTC del 29 es 22:42 del 28 en Lima.
    expect(fechaHora("2026-11-29T03:42:00Z")).toMatch(/28 nov.*22:42/)
  })

  it("dice hoy, mañana o el día de la semana", () => {
    const ahora = new Date("2026-11-28T15:00:00Z") // sábado 28, 10:00 en Lima
    expect(proximaApertura("2026-11-28T20:00:00Z", ahora)).toBe("hoy a las 15:00")
    expect(proximaApertura("2026-11-29T14:00:00Z", ahora)).toBe("mañana a las 09:00")
    expect(proximaApertura("2026-11-30T14:00:00Z", ahora)).toBe("el lunes a las 09:00")
  })
})
