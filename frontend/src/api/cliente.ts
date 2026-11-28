import { ErrorApi, ErrorRed, type ProblemDetail } from "@/api/errores"
import { obtenerToken, olvidarSesion, renovarSesion } from "@/api/sesion"
import { API_BASE } from "@/lib/config"

type Metodo = "GET" | "POST" | "PUT" | "PATCH" | "DELETE"
type ValorConsulta = string | number | boolean | null | undefined

export interface OpcionesPeticion {
  metodo?: Metodo
  /** Se envía como JSON; un FormData (subir imágenes) se envía tal cual. */
  cuerpo?: unknown
  /** Parámetros de la URL; los vacíos (null, undefined, "") se omiten. */
  consulta?: Record<string, ValorConsulta>
  /** Encabezados extra, por ejemplo los del anti-spam (`X-Formulario`, `X-Sitio-Web`). */
  encabezados?: Record<string, string>
  senal?: AbortSignal
}

/**
 * Llama a la API del backend (`/api/v1` + ruta).
 *
 * - Si hay sesión, manda el token en `Authorization: Bearer`.
 * - Si el token venció (401), renueva una vez con la cookie y repite la petición.
 * - Los errores llegan como {@link ErrorApi} (con el `codigo` del backend) o
 *   {@link ErrorRed} (no hubo respuesta).
 */
export async function pedir<T>(ruta: string, opciones: OpcionesPeticion = {}): Promise<T> {
  const tokenUsado = obtenerToken()
  const respuesta = await enviar(ruta, opciones, tokenUsado)

  if (respuesta.status === 401 && tokenUsado !== null && !ruta.startsWith("/auth/")) {
    // El token venció: una renovación (compartida entre todas las peticiones) y un reintento.
    if (await renovarSesion()) {
      return leer<T>(await enviar(ruta, opciones, obtenerToken()))
    }
    olvidarSesion()
  }
  return leer<T>(respuesta)
}

export const api = {
  get: <T>(ruta: string, opciones?: Omit<OpcionesPeticion, "metodo" | "cuerpo">) =>
    pedir<T>(ruta, { ...opciones, metodo: "GET" }),
  post: <T>(ruta: string, cuerpo?: unknown, opciones?: Omit<OpcionesPeticion, "metodo" | "cuerpo">) =>
    pedir<T>(ruta, { ...opciones, metodo: "POST", cuerpo }),
  put: <T>(ruta: string, cuerpo?: unknown, opciones?: Omit<OpcionesPeticion, "metodo" | "cuerpo">) =>
    pedir<T>(ruta, { ...opciones, metodo: "PUT", cuerpo }),
  patch: <T>(ruta: string, cuerpo?: unknown, opciones?: Omit<OpcionesPeticion, "metodo" | "cuerpo">) =>
    pedir<T>(ruta, { ...opciones, metodo: "PATCH", cuerpo }),
  delete: <T = void>(ruta: string, opciones?: Omit<OpcionesPeticion, "metodo" | "cuerpo">) =>
    pedir<T>(ruta, { ...opciones, metodo: "DELETE" }),
}

async function enviar(ruta: string, opciones: OpcionesPeticion, token: string | null): Promise<Response> {
  const encabezados: Record<string, string> = { Accept: "application/json", ...opciones.encabezados }
  let cuerpo: BodyInit | undefined
  if (opciones.cuerpo instanceof FormData) {
    cuerpo = opciones.cuerpo // el navegador pone el Content-Type con su boundary
  } else if (opciones.cuerpo !== undefined) {
    encabezados["Content-Type"] = "application/json"
    cuerpo = JSON.stringify(opciones.cuerpo)
  }
  if (token) encabezados.Authorization = `Bearer ${token}`

  try {
    return await fetch(url(ruta, opciones.consulta), {
      method: opciones.metodo ?? "GET",
      headers: encabezados,
      body: cuerpo,
      // La cookie de renovación solo viaja a /api/v1/auth, pero el checkout con
      // "Crear mi cuenta" la recibe en POST /pedidos: sin esto el navegador la ignoraría.
      credentials: "include",
      signal: opciones.senal,
    })
  } catch (error) {
    if (error instanceof DOMException && error.name === "AbortError") throw error
    throw new ErrorRed(error)
  }
}

async function leer<T>(respuesta: Response): Promise<T> {
  if (respuesta.ok) {
    if (respuesta.status === 204 || respuesta.headers.get("Content-Length") === "0") {
      return undefined as T
    }
    const texto = await respuesta.text()
    return (texto ? JSON.parse(texto) : undefined) as T
  }
  throw new ErrorApi(await problema(respuesta), reintentarEn(respuesta))
}

/** El ProblemDetail del backend, o uno armado si la respuesta no trae JSON (un proxy, por ejemplo). */
async function problema(respuesta: Response): Promise<ProblemDetail> {
  try {
    const cuerpo = (await respuesta.json()) as Partial<ProblemDetail>
    if (cuerpo && typeof cuerpo.codigo === "string") {
      return { ...cuerpo, status: cuerpo.status ?? respuesta.status, codigo: cuerpo.codigo }
    }
  } catch {
    // sin cuerpo JSON
  }
  return {
    status: respuesta.status,
    codigo: respuesta.status >= 500 ? "ERROR_INTERNO" : "SOLICITUD_INVALIDA",
    detail:
      respuesta.status >= 500
        ? "Ocurrió un error inesperado. Inténtalo de nuevo en unos minutos."
        : "No pudimos procesar la solicitud.",
  }
}

function reintentarEn(respuesta: Response): number | null {
  const valor = Number(respuesta.headers.get("Retry-After"))
  return Number.isFinite(valor) && valor > 0 ? valor : null
}

function url(ruta: string, consulta?: Record<string, ValorConsulta>): string {
  const parametros = new URLSearchParams()
  for (const [clave, valor] of Object.entries(consulta ?? {})) {
    if (valor !== null && valor !== undefined && valor !== "") parametros.append(clave, String(valor))
  }
  const texto = parametros.toString()
  return `${API_BASE}${ruta}${texto ? `?${texto}` : ""}`
}
