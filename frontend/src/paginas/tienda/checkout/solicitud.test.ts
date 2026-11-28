import { describe, expect, it } from "vitest"

import { armarSolicitud, DATOS_VACIOS, esquemaCheckout, type DatosCheckout } from "@/paginas/tienda/checkout/solicitud"

const DATOS: DatosCheckout = {
  ...DATOS_VACIOS,
  nombre: "  Ana Torres ",
  telefono: "987 654 321",
  distritoId: "1",
  direccion: "Av. Balta 123",
}

function errores(datos: DatosCheckout, celularFijo = false) {
  const resultado = esquemaCheckout(celularFijo).safeParse(datos)
  return Object.fromEntries((resultado.error?.issues ?? []).map((i) => [i.path.join("."), i.message]))
}

describe("reglas del checkout", () => {
  it("pide nombre, celular y distrito", () => {
    expect(errores(DATOS_VACIOS)).toEqual({
      nombre: "Escribe tu nombre",
      telefono: "Escribe tu celular",
      distritoId: "Elige tu distrito",
    })
  })

  it("con sesión no pide el celular (es el de la cuenta)", () => {
    expect(errores({ ...DATOS, telefono: "" }, true)).toEqual({})
  })

  it("el correo es opcional, pero si se escribe debe ser válido", () => {
    expect(errores(DATOS)).toEqual({})
    expect(errores({ ...DATOS, email: "ana@" })).toEqual({ email: "El correo no es válido" })
  })

  it('"Crear mi cuenta" exige correo y contraseña', () => {
    expect(errores({ ...DATOS, crearCuenta: true })).toEqual({
      email: "Escribe tu correo",
      password: "Escribe una contraseña para tu cuenta",
    })
    expect(errores({ ...DATOS, crearCuenta: true, email: "ana@correo.com", password: "corta" })).toEqual({
      password: "La contraseña debe tener entre 8 y 64 caracteres",
    })
  })
})

describe("armarSolicitud", () => {
  const lineas = [{ varianteId: 7, cantidad: 2 }]

  it("limpia los textos, normaliza el celular y omite lo vacío", () => {
    expect(armarSolicitud(DATOS, lineas, 30, false)).toEqual({
      items: lineas,
      totalEsperado: 30,
      nombre: "Ana Torres",
      telefono: "+51987654321",
      distritoId: 1,
      direccion: "Av. Balta 123",
      referencia: undefined,
      nota: undefined,
      email: undefined,
      crearCuenta: undefined,
      password: undefined,
    })
  })

  it("con sesión no manda el celular", () => {
    expect(armarSolicitud(DATOS, lineas, 30, true).telefono).toBeUndefined()
  })

  it("la contraseña solo viaja si se marcó crear cuenta", () => {
    expect(armarSolicitud({ ...DATOS, password: "clave12345" }, lineas, 30, false).password).toBeUndefined()
    expect(
      armarSolicitud({ ...DATOS, crearCuenta: true, email: "a@b.com", password: "clave12345" }, lineas, 30, false),
    ).toMatchObject({ crearCuenta: true, email: "a@b.com", password: "clave12345" })
  })
})
