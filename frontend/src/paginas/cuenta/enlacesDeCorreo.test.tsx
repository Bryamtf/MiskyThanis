import { screen } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it } from "vitest"

import { guardarSesion, olvidarSesion, useSesion } from "@/api/sesion"
import { RequiereSesion } from "@/components/RequiereSesion"
import { RestablecerPassword } from "@/paginas/cuenta/RestablecerPassword"
import { VerificarEmail } from "@/paginas/cuenta/VerificarEmail"
import { montar, problema, sesionDe, simularApi, USUARIO_CLIENTE } from "@/pruebas/utilidades"

beforeEach(() => olvidarSesion())

describe("verificar el correo", () => {
  it("usa el token una sola vez aunque React monte dos veces", async () => {
    guardarSesion(sesionDe(USUARIO_CLIENTE))
    const recibidas = simularApi((clave) =>
      clave === "POST /auth/verificar-email" ? new Response(null, { status: 204 }) : undefined,
    )
    montar([{ path: "/verificar-email", element: <VerificarEmail /> }], "/verificar-email?token=abc")

    expect(await screen.findByText("¡Correo confirmado!")).toBeInTheDocument()
    expect(recibidas.filter((r) => r.ruta === "/auth/verificar-email")).toHaveLength(1)
    expect(recibidas[0].cuerpo).toEqual({ token: "abc" })
    expect(useSesion.getState().usuario?.emailVerificado).toBe(true)
  })

  it("con un enlace vencido lo dice y ofrece ir a Mi cuenta", async () => {
    simularApi(() => problema(400, "TOKEN_INVALIDO", "El enlace no es válido o ya venció."))
    montar([{ path: "/verificar-email", element: <VerificarEmail /> }], "/verificar-email?token=viejo")

    expect(await screen.findByText("El enlace ya no sirve")).toBeInTheDocument()
  })
})

describe("restablecer la contraseña", () => {
  function abrir() {
    montar([{ path: "/restablecer-password", element: <RestablecerPassword /> }], "/restablecer-password?token=xyz")
    return userEvent.setup()
  }

  it("pide escribir la misma contraseña dos veces", async () => {
    const recibidas = simularApi(() => new Response(null, { status: 204 }))
    const usuario = abrir()

    await usuario.type(screen.getByLabelText(/^Nueva contraseña/), "clave12345")
    await usuario.type(screen.getByLabelText(/^Repite/), "clave99999")
    await usuario.click(screen.getByRole("button", { name: "Guardar contraseña" }))

    expect(await screen.findByText("Las contraseñas no coinciden")).toBeInTheDocument()
    expect(recibidas).toHaveLength(0)
  })

  it("cambia la contraseña con el token del enlace", async () => {
    const recibidas = simularApi(() => new Response(null, { status: 204 }))
    const usuario = abrir()

    await usuario.type(screen.getByLabelText(/^Nueva contraseña/), "clave12345")
    await usuario.type(screen.getByLabelText(/^Repite/), "clave12345")
    await usuario.click(screen.getByRole("button", { name: "Guardar contraseña" }))

    expect(await screen.findByText("Contraseña actualizada")).toBeInTheDocument()
    expect(recibidas[0]).toMatchObject({
      ruta: "/auth/restablecer-password",
      cuerpo: { token: "xyz", password: "clave12345" },
    })
  })

  it("si el enlace venció, ofrece pedir otro", async () => {
    simularApi(() => problema(400, "TOKEN_INVALIDO", "El enlace no es válido o ya venció."))
    const usuario = abrir()

    await usuario.type(screen.getByLabelText(/^Nueva contraseña/), "clave12345")
    await usuario.type(screen.getByLabelText(/^Repite/), "clave12345")
    await usuario.click(screen.getByRole("button", { name: "Guardar contraseña" }))

    expect(await screen.findByRole("link", { name: "Pedir un enlace nuevo" })).toHaveAttribute(
      "href",
      "/olvide-password",
    )
  })
})

describe("pantallas que piden sesión", () => {
  it("sin sesión llevan al login y recuerdan a dónde volver", async () => {
    const router = montar(
      [
        { path: "/cuenta", element: <RequiereSesion>Contenido privado</RequiereSesion> },
        { path: "/ingresar", element: <p>Pantalla de login</p> },
      ],
      "/cuenta",
    )

    expect(await screen.findByText("Pantalla de login")).toBeInTheDocument()
    expect(router.state.location.search).toBe("?volver=%2Fcuenta")
    expect(screen.queryByText("Contenido privado")).not.toBeInTheDocument()
  })

  it("mientras se recupera la sesión no redirige", () => {
    useSesion.setState({ estado: "cargando", usuario: null })
    montar([{ path: "/cuenta", element: <RequiereSesion>Contenido privado</RequiereSesion> }], "/cuenta")

    expect(screen.queryByText("Contenido privado")).not.toBeInTheDocument()
  })
})
