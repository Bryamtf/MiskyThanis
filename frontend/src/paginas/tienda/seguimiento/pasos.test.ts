import { describe, expect, it } from "vitest"

import type { SeguimientoVista } from "@/api/tipos"
import { pasosDelPedido } from "@/paginas/tienda/seguimiento/pasos"

function pedido(estado: SeguimientoVista["estado"]): SeguimientoVista {
  return {
    codigo: "YG-000042",
    estado,
    nombre: "Ana",
    telefono: "+51 9** *** 321",
    distrito: "Chiclayo",
    items: [],
    subtotal: 0,
    total: 0,
    creadoEn: "2026-11-28T15:00:00Z",
    confirmadoEn: estado === "PENDIENTE" ? null : "2026-11-28T15:10:00Z",
    enCaminoEn: null,
    entregadoEn: null,
    canceladoEn: null,
    canceladoPor: null,
    motivoCancelacion: null,
    puedeCancelar: estado === "PENDIENTE",
    whatsappUrl: null,
    contactoTiendaUrl: null,
  }
}

const estados = (p: SeguimientoVista) => pasosDelPedido(p).map((paso) => paso.estado)

describe("pasos del seguimiento", () => {
  it("marca el paso actual y los anteriores", () => {
    expect(estados(pedido("PENDIENTE"))).toEqual(["actual", "pendiente", "pendiente", "pendiente"])
    expect(estados(pedido("CONFIRMADO"))).toEqual(["hecho", "actual", "pendiente", "pendiente"])
    expect(estados(pedido("EN_CAMINO"))).toEqual(["hecho", "hecho", "actual", "pendiente"])
  })

  it("entregado tiene todos los pasos hechos", () => {
    expect(estados(pedido("ENTREGADO"))).toEqual(["hecho", "hecho", "hecho", "hecho"])
  })

  it("lleva la fecha de cada paso", () => {
    expect(pasosDelPedido(pedido("CONFIRMADO"))[1].fecha).toBe("2026-11-28T15:10:00Z")
  })
})
