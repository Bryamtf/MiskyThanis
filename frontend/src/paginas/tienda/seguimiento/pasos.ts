import type { SeguimientoVista } from "@/api/tipos"

export interface Paso {
  titulo: string
  ayuda: string
  fecha: string | null
  estado: "hecho" | "actual" | "pendiente"
}

/** Los cuatro pasos del pedido (como en el prototipo), con su fecha si ya pasaron. */
export function pasosDelPedido(pedido: SeguimientoVista): Paso[] {
  const pasos = [
    { titulo: "Pendiente", ayuda: "Esperando que confirmemos tu pedido por WhatsApp", fecha: pedido.creadoEn },
    { titulo: "Confirmado", ayuda: "Lo estamos preparando", fecha: pedido.confirmadoEn },
    { titulo: "En camino", ayuda: "Va hacia tu dirección", fecha: pedido.enCaminoEn },
    { titulo: "Entregado", ayuda: "¡Que lo disfrutes!", fecha: pedido.entregadoEn },
  ]
  const actual = { PENDIENTE: 0, CONFIRMADO: 1, EN_CAMINO: 2, ENTREGADO: 3, CANCELADO: -1 }[pedido.estado]
  return pasos.map((paso, i) => ({
    ...paso,
    estado: actual === 3 || i < actual ? "hecho" : i === actual ? "actual" : "pendiente",
  }))
}
