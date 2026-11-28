import { api } from "@/api/cliente"
import type { TokenFormulario } from "@/api/tipos"

/**
 * Anti-spam sin servicios externos (docs/fase1-diseno.md, sección 7):
 * - Token del formulario: se pide al abrirlo y se manda al enviarlo. Lleva la hora
 *   firmada por el backend: si se envía en menos de 3 segundos, no lo llenó una persona.
 * - Campo trampa: un campo oculto que una persona nunca llena; si llega con algo, es un bot.
 */
export const ENCABEZADO_TOKEN = "X-Formulario"
export const ENCABEZADO_TRAMPA = "X-Sitio-Web"

export function pedirTokenFormulario(): Promise<TokenFormulario> {
  return api.get<TokenFormulario>("/antispam/formulario")
}

/** Encabezados para enviar un formulario protegido. */
export function encabezadosAntispam(token: string | null, trampa: string): Record<string, string> {
  const encabezados: Record<string, string> = {}
  if (token) encabezados[ENCABEZADO_TOKEN] = token
  if (trampa) encabezados[ENCABEZADO_TRAMPA] = trampa
  return encabezados
}
