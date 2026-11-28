import { describe, expect, it } from "vitest"

import type { Horario, MetricasCliente } from "@/api/tipos"
import { textoFrecuencia } from "@/paginas/admin/clientes/metricas"
import { agregarTramo, copiarALaSemana, erroresHorario, quitarTramo } from "@/paginas/admin/configuracion/horario"
import { mover, problemaDeImagen } from "@/paginas/admin/productos/imagenes"
import { aplicarToque, conSigno, diferenciaContada, estadoStock, sinPendiente } from "@/paginas/admin/stock/ajustes"

describe("toques de − / + en el stock", () => {
  it("se acumulan por variante y se cancelan entre sí", () => {
    let pendientes = aplicarToque({}, 1, 1, 5)
    pendientes = aplicarToque(pendientes, 1, 1, 5)
    pendientes = aplicarToque(pendientes, 2, -1, 5)
    expect(pendientes).toEqual({ 1: 2, 2: -1 })

    pendientes = aplicarToque(pendientes, 2, 1, 5)
    expect(pendientes).toEqual({ 1: 2 })
    expect(sinPendiente(pendientes, 1)).toEqual({})
  })

  it("no dejan el stock negativo", () => {
    const pendientes = aplicarToque(aplicarToque({}, 1, -1, 2), 1, -1, 2)
    expect(pendientes).toEqual({ 1: -2 })
    expect(aplicarToque(pendientes, 1, -1, 2)).toBe(pendientes)
  })

  it("un conteo se manda como diferencia", () => {
    expect(diferenciaContada(10, 7)).toBe(-3)
    expect(diferenciaContada(4, 9)).toBe(5)
    expect(conSigno(-3)).toBe("−3")
    expect(conSigno(5)).toBe("+5")
  })

  it("marca agotado, bajo u OK", () => {
    expect(estadoStock(0, 3)).toBe("AGOTADO")
    expect(estadoStock(3, 3)).toBe("BAJO")
    expect(estadoStock(4, 3)).toBe("OK")
  })
})

const SEMANA_VACIA: Horario = { lun: [], mar: [], mie: [], jue: [], vie: [], sab: [], dom: [] }

describe("editor de horario", () => {
  it("acepta horario partido y días cerrados", () => {
    const partido = {
      ...SEMANA_VACIA,
      lun: [
        { desde: "09:00", hasta: "13:00" },
        { desde: "15:00", hasta: "20:00" },
      ],
    }
    expect(erroresHorario(partido)).toEqual([])
  })

  it("rechaza tramos al revés o que se superponen, como el backend", () => {
    expect(erroresHorario({ ...SEMANA_VACIA, mar: [{ desde: "20:00", hasta: "09:00" }] })).toEqual([
      "Martes: la hora de inicio (20:00) debe ser anterior a la de fin (09:00)",
    ])
    expect(
      erroresHorario({
        ...SEMANA_VACIA,
        mie: [
          { desde: "09:00", hasta: "14:00" },
          { desde: "13:00", hasta: "18:00" },
        ],
      }),
    ).toEqual(["Miércoles: los tramos se superponen"])
  })

  it("agrega, quita y copia tramos", () => {
    let horario = agregarTramo(SEMANA_VACIA, "lun")
    horario = agregarTramo(horario, "lun")
    expect(horario.lun).toEqual([
      { desde: "09:00", hasta: "13:00" },
      { desde: "15:00", hasta: "20:00" },
    ])
    const copiado = copiarALaSemana(horario, "lun")
    expect(copiado.sab).toEqual(horario.lun)
    expect(copiado.dom).toEqual([]) // el domingo no se copia
    expect(quitarTramo(horario, "lun", 0).lun).toEqual([{ desde: "15:00", hasta: "20:00" }])
  })
})

describe("fotos de producto", () => {
  const foto = (tipo: string, bytes = 1000) => new File([new Uint8Array(bytes)], "foto", { type: tipo })

  it("revisa tipo, tamaño y cantidad antes de subir", () => {
    expect(problemaDeImagen(foto("image/webp"), 0)).toBeNull()
    expect(problemaDeImagen(foto("image/gif"), 0)).toMatch(/JPG, PNG o WebP/)
    expect(problemaDeImagen(foto("image/png", 6 * 1024 * 1024), 0)).toMatch(/5 MB/)
    expect(problemaDeImagen(foto("image/png"), 6)).toMatch(/hasta 6 fotos/)
  })

  it("mueve una foto sin salirse de la lista", () => {
    expect(mover([1, 2, 3], 0, 1)).toEqual([2, 1, 3])
    expect(mover([1, 2, 3], 0, -1)).toEqual([1, 2, 3])
  })
})

describe("frecuencia de compra", () => {
  const metricas = (frecuenciaDias: number | null) => ({ frecuenciaDias }) as MetricasCliente

  it("se muestra en días, o — con menos de dos entregas", () => {
    expect(textoFrecuencia(metricas(6.6))).toBe("Cada 7 días")
    expect(textoFrecuencia(metricas(1))).toBe("Cada día")
    expect(textoFrecuencia(metricas(null))).toBe("—")
  })
})
