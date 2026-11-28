import { ZONA_HORARIA } from "@/lib/config"

/** S/ 12.50 (los montos llegan del backend como número con 2 decimales). */
export function soles(monto: number | string | null | undefined): string {
  const valor = Number(monto ?? 0)
  return `S/ ${(Number.isFinite(valor) ? valor : 0).toFixed(2)}`
}

const formatoFechaHora = new Intl.DateTimeFormat("es-PE", {
  timeZone: ZONA_HORARIA,
  day: "numeric",
  month: "short",
  hour: "2-digit",
  minute: "2-digit",
  hour12: false,
})

const formatoFecha = new Intl.DateTimeFormat("es-PE", {
  timeZone: ZONA_HORARIA,
  day: "numeric",
  month: "short",
  year: "numeric",
})

const formatoHora = new Intl.DateTimeFormat("es-PE", {
  timeZone: ZONA_HORARIA,
  hour: "2-digit",
  minute: "2-digit",
  hour12: false,
})

const formatoDia = new Intl.DateTimeFormat("es-PE", {
  timeZone: ZONA_HORARIA,
  weekday: "long",
})

/** "28 nov, 10:42" en hora de Lima. */
export function fechaHora(iso: string | null | undefined): string {
  return iso ? formatoFechaHora.format(new Date(iso)).replace(".", "") : "—"
}

/** "28 nov 2026" en hora de Lima. */
export function fecha(iso: string | null | undefined): string {
  return iso ? formatoFecha.format(new Date(iso)).replace(".", "") : "—"
}

/** "10:42" en hora de Lima. */
export function hora(iso: string | null | undefined): string {
  return iso ? formatoHora.format(new Date(iso)) : "—"
}

/**
 * Cuándo vuelve a abrir la tienda, en palabras: "hoy a las 15:00", "mañana a las 09:00"
 * o "el lunes a las 09:00".
 */
export function proximaApertura(iso: string, ahora: Date = new Date()): string {
  const apertura = new Date(iso)
  const dias = diferenciaDeDias(ahora, apertura)
  const aLas = `a las ${hora(iso)}`
  if (dias === 0) return `hoy ${aLas}`
  if (dias === 1) return `mañana ${aLas}`
  return `el ${formatoDia.format(apertura)} ${aLas}`
}

/** Días de calendario (en Lima) entre dos momentos. */
function diferenciaDeDias(desde: Date, hasta: Date): number {
  const dia = (d: Date) => {
    const [a, m, n] = new Intl.DateTimeFormat("en-CA", { timeZone: ZONA_HORARIA }).format(d).split("-").map(Number)
    return Date.UTC(a, m - 1, n)
  }
  return Math.round((dia(hasta) - dia(desde)) / 86_400_000)
}

/**
 * Celular como lo guarda el backend (+519XXXXXXXX), aceptando lo que la gente escribe:
 * "987 654 321", "987-654-321", "51987654321" o "+51 987 654 321". Null si no es un
 * celular peruano.
 */
export function normalizarCelular(texto: string): string | null {
  let digitos = texto.replace(/\D/g, "")
  if (digitos.length === 11 && digitos.startsWith("51")) digitos = digitos.slice(2)
  return /^9\d{8}$/.test(digitos) ? `+51${digitos}` : null
}

/** +51987654321 → "987 654 321". */
export function celularVisible(celular: string | null | undefined): string {
  if (!celular) return ""
  const local = celular.replace(/^\+51/, "")
  return local.length === 9 ? `${local.slice(0, 3)} ${local.slice(3, 6)} ${local.slice(6)}` : celular
}
