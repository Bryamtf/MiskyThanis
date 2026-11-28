import { describe, expect, it, vi } from "vitest"

import { ErrorApi } from "@/api/errores"
import { aplicarErroresDelServidor, celular, contrasena, correo, textoOpcional } from "@/lib/validacion"

describe("reglas de los formularios", () => {
  it("normaliza el celular al formato del backend", () => {
    expect(celular.parse(" 987 654 321 ")).toBe("+51987654321")
    expect(celular.safeParse("12345").error?.issues[0].message).toMatch(/9 dígitos/)
  })

  it("pide contraseñas de 8 a 64 caracteres, como el backend", () => {
    expect(contrasena.safeParse("1234567").success).toBe(false)
    expect(contrasena.safeParse("12345678").success).toBe(true)
    expect(contrasena.safeParse("x".repeat(65)).success).toBe(false)
  })

  it("valida el correo con mensajes en español", () => {
    expect(correo.safeParse("").error?.issues[0].message).toBe("Escribe tu correo")
    expect(correo.safeParse("ana@").error?.issues[0].message).toBe("El correo no es válido")
    expect(correo.parse(" ana@correo.com ")).toBe("ana@correo.com")
  })

  it("convierte un texto opcional vacío en undefined", () => {
    const direccion = textoOpcional(200, "La dirección")
    expect(direccion.parse("   ")).toBeUndefined()
    expect(direccion.safeParse("x".repeat(201)).error?.issues[0].message).toBe(
      "La dirección admite hasta 200 caracteres",
    )
  })
})

describe("aplicarErroresDelServidor", () => {
  it("pone cada error del backend en su campo", () => {
    const setError = vi.fn()
    const error = new ErrorApi({
      status: 400,
      codigo: "VALIDACION",
      detail: "Hay datos inválidos en la solicitud.",
      errores: { telefono: "Escribe tu celular", email: "El correo no es válido" },
    })

    expect(aplicarErroresDelServidor(error, setError)).toBe(true)
    expect(setError).toHaveBeenCalledWith("telefono", { type: "server", message: "Escribe tu celular" })
    expect(setError).toHaveBeenCalledWith("email", { type: "server", message: "El correo no es válido" })
  })

  it("no hace nada con errores que no son de campos", () => {
    const setError = vi.fn()
    expect(aplicarErroresDelServidor(new ErrorApi({ status: 409, codigo: "TIENDA_CERRADA" }), setError)).toBe(false)
    expect(aplicarErroresDelServidor(new Error("x"), setError)).toBe(false)
    expect(setError).not.toHaveBeenCalled()
  })
})
