import { screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it } from "vitest"

import { obtenerToken, olvidarSesion, useSesion } from "@/api/sesion"
import { Ingresar } from "@/paginas/cuenta/Ingresar"
import { montar, problema, sesionDe, simularApi, USUARIO_CLIENTE } from "@/pruebas/utilidades"

const ADMIN = { ...USUARIO_CLIENTE, id: 1, nombre: "Admin", email: "admin@misky.pe", rol: "ADMIN" as const }

function abrir(inicial = "/ingresar") {
  return montar(
    [
      { path: "/ingresar", element: <Ingresar /> },
      { path: "*", element: <p>Otra pantalla</p> },
    ],
    inicial,
  )
}

async function entrar(email = "ana@correo.com", password = "clave12345") {
  const usuario = userEvent.setup()
  await usuario.type(screen.getByLabelText(/^Correo/), email)
  await usuario.type(screen.getByLabelText(/^Contraseña/), password)
  await usuario.click(screen.getByRole("button", { name: "Iniciar sesión" }))
}

beforeEach(() => olvidarSesion())

describe("iniciar sesión", () => {
  it("un cliente sin destino va a Mi cuenta y queda con la sesión abierta", async () => {
    const recibidas = simularApi((clave) =>
      clave === "POST /auth/login" ? Response.json(sesionDe(USUARIO_CLIENTE)) : undefined,
    )
    const router = abrir()

    await entrar()

    await waitFor(() => expect(router.state.location.pathname).toBe("/cuenta"))
    expect(recibidas[0].cuerpo).toEqual({ email: "ana@correo.com", password: "clave12345" })
    expect(obtenerToken()).toBe("token-5")
    expect(useSesion.getState().estado).toBe("autenticado")
  })

  it("vuelve al checkout si venía de ahí", async () => {
    simularApi((clave) => (clave === "POST /auth/login" ? Response.json(sesionDe(USUARIO_CLIENTE)) : undefined))
    const router = abrir("/ingresar?volver=%2Fcheckout")

    await entrar()

    await waitFor(() => expect(router.state.location.pathname).toBe("/checkout"))
  })

  it("el admin va al panel", async () => {
    simularApi((clave) => (clave === "POST /auth/login" ? Response.json(sesionDe(ADMIN)) : undefined))
    const router = abrir()

    await entrar("admin@misky.pe")

    await waitFor(() => expect(router.state.location.pathname).toBe("/admin"))
  })

  it("no sigue un ?volver= hacia otro sitio", async () => {
    simularApi((clave) => (clave === "POST /auth/login" ? Response.json(sesionDe(USUARIO_CLIENTE)) : undefined))
    const router = abrir("/ingresar?volver=https%3A%2F%2Fsitio-falso.com")

    await entrar()

    await waitFor(() => expect(router.state.location.pathname).toBe("/cuenta"))
  })

  it("muestra el error del backend sin decir si el correo existe", async () => {
    simularApi(() => problema(401, "CREDENCIALES_INVALIDAS", "El correo o la contraseña no son correctos."))
    abrir()

    await entrar()

    expect(await screen.findByRole("alert")).toHaveTextContent("El correo o la contraseña no son correctos.")
    expect(useSesion.getState().estado).toBe("anonimo")
  })

  it("con la cuenta bloqueada dice hasta qué hora", async () => {
    simularApi(() =>
      problema(423, "CUENTA_BLOQUEADA", "Demasiados intentos.", { bloqueadaHasta: "2026-11-28T20:15:00Z" }),
    )
    abrir()

    await entrar()

    // 20:15 UTC son las 15:15 en Lima.
    expect(await screen.findByRole("alert")).toHaveTextContent("después de las 15:15")
  })

  it("no pide el token del formulario (el gestor de contraseñas envía al instante)", async () => {
    const recibidas = simularApi((clave) =>
      clave === "POST /auth/login" ? Response.json(sesionDe(USUARIO_CLIENTE)) : undefined,
    )
    abrir()

    await entrar()

    await waitFor(() => expect(recibidas.some((r) => r.ruta === "/auth/login")).toBe(true))
    expect(recibidas.some((r) => r.ruta === "/antispam/formulario")).toBe(false)
  })
})
