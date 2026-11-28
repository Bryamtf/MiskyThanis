import { infiniteQueryOptions, queryOptions } from "@tanstack/react-query"

import { clienteConsultas } from "@/app/consultas"
import { api } from "@/api/cliente"
import { guardarSesion, olvidarSesion } from "@/api/sesion"
import type { ContactoCuenta, MiPedidoDetalle, PaginaMisPedidos, PerfilUsuario, SesionRespuesta } from "@/api/tipos"

/** Todo lo que es de la cuenta va bajo esta clave: al cerrar sesión se borra de una vez. */
export const CLAVE_CUENTA = ["me"] as const

// --- Autenticación ----------------------------------------------------------------

export async function iniciarSesion(email: string, password: string, encabezados: Record<string, string>) {
  const sesion = await api.post<SesionRespuesta>("/auth/login", { email, password }, { encabezados })
  guardarSesion(sesion)
  return sesion
}

export async function registrarse(
  datos: { nombre: string; email: string; password: string; telefono: string },
  encabezados: Record<string, string>,
) {
  const sesion = await api.post<SesionRespuesta>("/auth/registro", datos, { encabezados })
  guardarSesion(sesion)
  return sesion
}

/**
 * Cierra la sesión de este dispositivo y olvida lo que el navegador tenía de la cuenta.
 * El carrito se queda: es del navegador, no de la cuenta.
 */
export async function cerrarSesion() {
  try {
    await api.post<void>("/auth/logout")
  } finally {
    olvidarSesion()
    clienteConsultas.removeQueries({ queryKey: CLAVE_CUENTA })
  }
}

export function verificarEmail(token: string) {
  return api.post<void>("/auth/verificar-email", { token })
}

/** El backend responde igual exista o no la cuenta. */
export function reenviarVerificacion(email: string, encabezados: Record<string, string> = {}) {
  return api.post<void>("/auth/reenviar-verificacion", { email }, { encabezados })
}

/** El backend responde igual exista o no la cuenta. */
export function olvidePassword(email: string, encabezados: Record<string, string>) {
  return api.post<void>("/auth/olvide-password", { email }, { encabezados })
}

/** Cambia la contraseña con el enlace del correo. El backend cierra todas las sesiones. */
export async function restablecerPassword(token: string, password: string) {
  await api.post<void>("/auth/restablecer-password", { token, password })
  olvidarSesion()
}

// --- Mi cuenta --------------------------------------------------------------------

export const consultaPerfil = queryOptions({
  queryKey: [...CLAVE_CUENTA, "perfil"],
  queryFn: ({ signal }) => api.get<PerfilUsuario>("/me", { senal: signal }),
})

export function cambiarNombre(nombre: string) {
  return api.patch<PerfilUsuario>("/me", { nombre })
}

/** Cierra las demás sesiones; este dispositivo recibe una sesión nueva. */
export async function cambiarPassword(actual: string, nueva: string) {
  const sesion = await api.put<SesionRespuesta>("/me/password", { actual, nueva })
  guardarSesion(sesion)
  return sesion
}

export function guardarDireccion(datos: { distritoId: number; direccion?: string; referencia?: string }) {
  return api.put<ContactoCuenta>("/me/direccion", datos)
}

export const consultaMisPedidos = infiniteQueryOptions({
  queryKey: [...CLAVE_CUENTA, "pedidos"],
  queryFn: ({ pageParam, signal }) =>
    api.get<PaginaMisPedidos>("/me/pedidos", { consulta: { page: pageParam, size: 10 }, senal: signal }),
  initialPageParam: 0,
  getNextPageParam: (ultima) => (ultima.pagina + 1 < ultima.totalPaginas ? ultima.pagina + 1 : undefined),
})

export function consultaMiPedido(codigo: string) {
  return queryOptions({
    queryKey: [...CLAVE_CUENTA, "pedido", codigo],
    queryFn: ({ signal }) => api.get<MiPedidoDetalle>(`/me/pedidos/${encodeURIComponent(codigo)}`, { senal: signal }),
  })
}
