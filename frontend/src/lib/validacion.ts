import type { FieldValues, Path, UseFormSetError } from "react-hook-form"
import { z } from "zod"

import { ErrorApi } from "@/api/errores"
import { normalizarCelular } from "@/lib/formato"

/**
 * Reglas de los formularios, con los mismos límites y mensajes que el backend
 * (DtosAuth, VistasPedidos, VistasClientes). Así el error aparece antes de enviar, y si
 * el backend igual rechaza algo, {@link aplicarErroresDelServidor} lo pone en su campo.
 */

/** Acepta "987 654 321", "51987654321", "+51 987…" y lo convierte en +519XXXXXXXX. */
export const celular = z
  .string()
  .trim()
  .transform((texto, ctx) => {
    const normalizado = normalizarCelular(texto)
    if (!normalizado) {
      ctx.addIssue({ code: "custom", message: "Escribe un celular de 9 dígitos que empiece con 9" })
      return z.NEVER
    }
    return normalizado
  })

export const nombre = z.string().trim().min(1, "Escribe tu nombre").max(100, "El nombre admite hasta 100 caracteres")

export const correo = z
  .string()
  .trim()
  .min(1, "Escribe tu correo")
  .max(254, "El correo es demasiado largo")
  .pipe(z.email("El correo no es válido"))

/** BCrypt solo usa 72 bytes: 64 caracteres dejan margen para tildes y emojis. */
export const contrasena = z
  .string()
  .min(8, "La contraseña debe tener entre 8 y 64 caracteres")
  .max(64, "La contraseña debe tener entre 8 y 64 caracteres")

/** Para iniciar sesión no se revisa el largo: solo que se haya escrito algo. */
export const contrasenaIngresada = z.string().min(1, "Escribe tu contraseña")

/** Contraseña nueva escrita dos veces (restablecer y cambiar contraseña). */
export const contrasenaNueva = { nueva: contrasena, repetida: z.string() }

/** Para `.superRefine`: marca "repetida" si no coincide con "nueva". */
export function revisarRepetida(datos: { nueva: string; repetida: string }, ctx: z.RefinementCtx): void {
  if (datos.nueva !== datos.repetida) {
    ctx.addIssue({ code: "custom", path: ["repetida"], message: "Las contraseñas no coinciden" })
  }
}

/** Texto opcional: vacío se envía como undefined (el backend lo guarda como null). */
export function textoOpcional(maximo: number, etiqueta: string) {
  return z
    .string()
    .trim()
    .max(maximo, `${etiqueta} admite hasta ${maximo} caracteres`)
    .transform((texto) => (texto === "" ? undefined : texto))
}

/**
 * Si el backend respondió 400 con `errores: {campo: mensaje}`, pone cada mensaje en su
 * campo del formulario.
 *
 * @returns true si había errores por campo (no hace falta otro aviso general)
 */
export function aplicarErroresDelServidor<T extends FieldValues>(
  error: unknown,
  setError: UseFormSetError<T>,
): boolean {
  if (!(error instanceof ErrorApi)) return false
  const campos = Object.entries(error.errores)
  for (const [campo, mensaje] of campos) {
    setError(campo as Path<T>, { type: "server", message: mensaje })
  }
  return campos.length > 0
}
