/**
 * Toques de − / + en la pantalla de stock: se acumulan por variante y se guardan como un
 * solo AJUSTE con la diferencia (así el historial no queda con un movimiento por toque).
 */
export type Pendientes = Readonly<Record<number, number>>

/** Suma un toque (+1 o −1) sin dejar que el stock quede negativo. 0 quita el pendiente. */
export function aplicarToque(
  pendientes: Pendientes,
  varianteId: number,
  paso: number,
  stockActual: number,
): Pendientes {
  const nuevo = (pendientes[varianteId] ?? 0) + paso
  if (stockActual + nuevo < 0) return pendientes
  const resultado = { ...pendientes }
  if (nuevo === 0) delete resultado[varianteId]
  else resultado[varianteId] = nuevo
  return resultado
}

export function sinPendiente(pendientes: Pendientes, varianteId: number): Pendientes {
  const resultado = { ...pendientes }
  delete resultado[varianteId]
  return resultado
}

/** Para un AJUSTE el admin escribe el stock que contó; el backend recibe la diferencia. */
export function diferenciaContada(stockActual: number, contado: number): number {
  return contado - stockActual
}

/** "+3", "−2" (con el signo menos tipográfico). */
export function conSigno(numero: number): string {
  return numero > 0 ? `+${numero}` : numero < 0 ? `−${Math.abs(numero)}` : "0"
}

export type EstadoStock = "OK" | "BAJO" | "AGOTADO"

export function estadoStock(stock: number, minimo: number): EstadoStock {
  if (stock <= 0) return "AGOTADO"
  return stock <= minimo ? "BAJO" : "OK"
}
