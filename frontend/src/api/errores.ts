/**
 * Errores del backend: siempre llegan como ProblemDetail (RFC 9457) con un `codigo`
 * legible, por ejemplo STOCK_INSUFICIENTE o TIENDA_CERRADA.
 */
export interface ProblemDetail {
  type?: string
  title?: string
  status: number
  detail?: string
  instance?: string
  codigo: string
  /** Errores de validación por campo: { telefono: "Escribe tu celular" }. */
  errores?: Record<string, string>
  [extra: string]: unknown
}

/** El backend respondió con un error (4xx o 5xx). */
export class ErrorApi extends Error {
  readonly estado: number
  readonly codigo: string
  readonly errores: Record<string, string>
  readonly problema: ProblemDetail
  /** Solo en 429: cuántos segundos esperar antes de reintentar. */
  readonly reintentarEnSegundos: number | null

  constructor(problema: ProblemDetail, reintentarEnSegundos: number | null = null) {
    super(problema.detail ?? problema.title ?? "Ocurrió un error.")
    this.name = "ErrorApi"
    this.estado = problema.status
    this.codigo = problema.codigo
    this.errores = problema.errores ?? {}
    this.problema = problema
    this.reintentarEnSegundos = reintentarEnSegundos
  }

  /** Un dato extra del ProblemDetail, por ejemplo `carrito` o `proximaApertura`. */
  extra<T = unknown>(clave: string): T | undefined {
    return this.problema[clave] as T | undefined
  }
}

/** No hubo respuesta: sin internet, o el servidor de Render todavía se está despertando. */
export class ErrorRed extends Error {
  constructor(causa?: unknown) {
    super("No pudimos conectarnos con la tienda. Revisa tu internet e inténtalo de nuevo.", { cause: causa })
    this.name = "ErrorRed"
  }
}

/** Texto para mostrarle a la persona, sea cual sea el error. */
export function mensajeDeError(error: unknown): string {
  if (error instanceof ErrorApi) {
    if (error.estado === 429 && error.reintentarEnSegundos) {
      return `Hiciste demasiados intentos seguidos. Vuelve a intentarlo en ${esperaEnPalabras(error.reintentarEnSegundos)}.`
    }
    return error.message
  }
  if (error instanceof ErrorRed) return error.message
  return "Ocurrió un error inesperado. Inténtalo de nuevo en unos minutos."
}

function esperaEnPalabras(segundos: number): string {
  if (segundos < 60) return segundos === 1 ? "1 segundo" : `${segundos} segundos`
  const minutos = Math.ceil(segundos / 60)
  return minutos === 1 ? "1 minuto" : `${minutos} minutos`
}
