import type { MetricasCliente } from "@/api/tipos"

/** "Cada 7 días", "—" si todavía no tiene dos entregas. */
export function textoFrecuencia(metricas: MetricasCliente): string {
  if (metricas.frecuenciaDias === null) return "—"
  const dias = Math.round(Number(metricas.frecuenciaDias))
  return dias <= 1 ? "Cada día" : `Cada ${dias} días`
}
