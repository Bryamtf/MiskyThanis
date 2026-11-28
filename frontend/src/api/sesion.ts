import { create } from "zustand"

import { API_BASE } from "@/lib/config"
import type { PerfilUsuario, SesionRespuesta } from "@/api/tipos"

/**
 * Sesión del usuario.
 *
 * - El token de acceso (dura ~15 min) vive SOLO en memoria, en esta variable: nunca en
 *   localStorage, donde cualquier script inyectado podría leerlo.
 * - El token de renovación viaja en la cookie `mt_refresh` (HttpOnly): JavaScript no la
 *   ve, el navegador la manda sola a /api/v1/auth.
 * - Al recargar la página el token se pierde; {@link restaurarSesion} pide uno nuevo con
 *   la cookie.
 */
let tokenAcceso: string | null = null

/** Una sola renovación a la vez: las peticiones que llegan mientras tanto esperan esta. */
let renovacionEnCurso: Promise<boolean> | null = null

type EstadoSesion = "cargando" | "anonimo" | "autenticado"

interface AlmacenSesion {
  estado: EstadoSesion
  usuario: PerfilUsuario | null
}

/** Quién está logueado, para los componentes. El token no está aquí a propósito. */
export const useSesion = create<AlmacenSesion>(() => ({ estado: "cargando", usuario: null }))

export function obtenerToken(): string | null {
  return tokenAcceso
}

/** Guarda la sesión que devolvió login, registro, renovación o el checkout con "Crear mi cuenta". */
export function guardarSesion(sesion: SesionRespuesta): void {
  tokenAcceso = sesion.accessToken
  useSesion.setState({ estado: "autenticado", usuario: sesion.usuario })
}

/** Olvida la sesión en este navegador (la cookie la borra el backend en /auth/logout). */
export function olvidarSesion(): void {
  tokenAcceso = null
  useSesion.setState({ estado: "anonimo", usuario: null })
}

/** Actualiza los datos del usuario sin tocar el token (por ejemplo, al cambiar su nombre). */
export function actualizarUsuario(usuario: PerfilUsuario): void {
  useSesion.setState({ usuario })
}

/**
 * Pide un token de acceso nuevo con la cookie. Si ya hay una renovación en curso, espera
 * esa en lugar de lanzar otra.
 *
 * Si falla, reintenta una vez: dos pestañas pueden renovar a la vez, y la segunda llega
 * con una cookie que la primera acaba de usar; el backend la rechaza sin castigo y, para
 * el reintento, el navegador ya tiene la cookie nueva.
 *
 * @returns true si hay sesión
 */
export function renovarSesion(): Promise<boolean> {
  renovacionEnCurso ??= intentarRenovar(2).finally(() => {
    renovacionEnCurso = null
  })
  return renovacionEnCurso
}

/** Al abrir la tienda: recupera la sesión si la cookie sigue vigente. */
export async function restaurarSesion(): Promise<void> {
  const haySesion = await renovarSesion().catch(() => false)
  if (!haySesion) olvidarSesion()
}

async function intentarRenovar(intentos: number): Promise<boolean> {
  for (let i = 1; i <= intentos; i++) {
    let respuesta: Response
    try {
      respuesta = await fetch(`${API_BASE}/auth/refresh`, {
        method: "POST",
        credentials: "include",
        headers: { Accept: "application/json" },
      })
    } catch {
      return false // sin conexión: no hay forma de saberlo; se trata como sin sesión
    }
    if (respuesta.ok) {
      guardarSesion((await respuesta.json()) as SesionRespuesta)
      return true
    }
    if (respuesta.status !== 401 || i === intentos) break
    await esperar(250)
  }
  olvidarSesion()
  return false
}

function esperar(ms: number): Promise<void> {
  return new Promise((resolver) => setTimeout(resolver, ms))
}
