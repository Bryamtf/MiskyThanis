import { beforeEach, describe, expect, it, vi } from "vitest"

import { api } from "@/api/cliente"
import { ErrorApi, ErrorRed, mensajeDeError } from "@/api/errores"
import { guardarSesion, obtenerToken, olvidarSesion, useSesion } from "@/api/sesion"

const USUARIO = { id: 1, nombre: "Ana", email: "ana@correo.com", rol: "CLIENTE" as const, emailVerificado: true }

function sesion(token: string) {
  return { accessToken: token, tipo: "Bearer", expiraEn: "2026-11-28T20:00:00Z", usuario: USUARIO }
}

function json(cuerpo: unknown, estado = 200, encabezados: Record<string, string> = {}) {
  return new Response(JSON.stringify(cuerpo), {
    status: estado,
    headers: { "Content-Type": "application/json", ...encabezados },
  })
}

function problema(estado: number, codigo: string, extra: Record<string, unknown> = {}, encabezados = {}) {
  return json({ status: estado, codigo, detail: `detalle ${codigo}`, ...extra }, estado, encabezados)
}

/** fetch falso: responde según la ruta, y guarda cada llamada para revisarla. */
function simularFetch(responder: (ruta: string, init: RequestInit) => Response | Promise<Response>) {
  const llamadas: { ruta: string; url: string; init: RequestInit }[] = []
  vi.stubGlobal(
    "fetch",
    vi.fn(async (url: string, init: RequestInit) => {
      const ruta = new URL(url).pathname.replace("/api/v1", "")
      llamadas.push({ ruta, url, init })
      return responder(ruta, init)
    }),
  )
  return llamadas
}

const autorizacion = (init: RequestInit) => (init.headers as Record<string, string>).Authorization

beforeEach(() => {
  olvidarSesion()
})

describe("cliente de la API", () => {
  it("manda el token de la sesión y JSON con credenciales", async () => {
    guardarSesion(sesion("token-1"))
    const llamadas = simularFetch(() => json({ ok: true }))

    await api.post("/pedidos", { a: 1 })

    expect(autorizacion(llamadas[0].init)).toBe("Bearer token-1")
    expect(llamadas[0].init.body).toBe('{"a":1}')
    expect(llamadas[0].init.credentials).toBe("include")
  })

  it("arma la consulta omitiendo los valores vacíos", async () => {
    const llamadas = simularFetch(() => json([]))

    await api.get("/catalogo/productos", { consulta: { q: "fresa", categoria: "", page: 0, sabor: undefined } })

    expect(llamadas[0].url).toBe("http://localhost:8080/api/v1/catalogo/productos?q=fresa&page=0")
  })

  it("si el token venció, renueva una vez y repite la petición", async () => {
    guardarSesion(sesion("viejo"))
    const llamadas = simularFetch((ruta, init) => {
      if (ruta === "/auth/refresh") return json(sesion("nuevo"))
      return autorizacion(init) === "Bearer nuevo" ? json({ ok: true }) : problema(401, "NO_AUTENTICADO")
    })

    await expect(api.get("/me")).resolves.toEqual({ ok: true })

    expect(llamadas.map((l) => l.ruta)).toEqual(["/me", "/auth/refresh", "/me"])
    expect(obtenerToken()).toBe("nuevo")
  })

  it("varias peticiones con el token vencido comparten una sola renovación", async () => {
    guardarSesion(sesion("viejo"))
    let renovaciones = 0
    simularFetch(async (ruta, init) => {
      if (ruta === "/auth/refresh") {
        renovaciones++
        await new Promise((r) => setTimeout(r, 20))
        return json(sesion("nuevo"))
      }
      return autorizacion(init) === "Bearer nuevo" ? json({ ruta }) : problema(401, "NO_AUTENTICADO")
    })

    await Promise.all([api.get("/me"), api.get("/me/pedidos"), api.get("/me/contacto")])

    expect(renovaciones).toBe(1)
  })

  it("si la renovación falla, reintenta una vez y luego cierra la sesión", async () => {
    guardarSesion(sesion("viejo"))
    const llamadas = simularFetch((ruta) =>
      ruta === "/auth/refresh" ? problema(401, "SESION_INVALIDA") : problema(401, "NO_AUTENTICADO"),
    )

    await expect(api.get("/me")).rejects.toMatchObject({ codigo: "NO_AUTENTICADO" })

    expect(llamadas.filter((l) => l.ruta === "/auth/refresh")).toHaveLength(2)
    expect(useSesion.getState()).toMatchObject({ estado: "anonimo", usuario: null })
  })

  it("sin sesión, un 401 no intenta renovar", async () => {
    const llamadas = simularFetch(() => problema(401, "NO_AUTENTICADO"))

    await expect(api.get("/admin/dashboard")).rejects.toBeInstanceOf(ErrorApi)
    expect(llamadas).toHaveLength(1)
  })

  it("convierte el ProblemDetail en ErrorApi con su código y errores por campo", async () => {
    simularFetch(() => problema(400, "VALIDACION", { errores: { telefono: "Escribe tu celular" } }))

    const error = await api.post("/pedidos", {}).catch((e: unknown) => e)

    expect(error).toBeInstanceOf(ErrorApi)
    expect(error).toMatchObject({ estado: 400, codigo: "VALIDACION", errores: { telefono: "Escribe tu celular" } })
  })

  it("lee el Retry-After de un 429 y arma un mensaje claro", async () => {
    simularFetch(() => problema(429, "DEMASIADAS_SOLICITUDES", {}, { "Retry-After": "120" }))

    const error = (await api.post("/auth/login", {}).catch((e: unknown) => e)) as ErrorApi

    expect(error.reintentarEnSegundos).toBe(120)
    expect(mensajeDeError(error)).toBe("Hiciste demasiados intentos seguidos. Vuelve a intentarlo en 2 minutos.")
  })

  it("sin respuesta del servidor lanza ErrorRed", async () => {
    vi.stubGlobal("fetch", vi.fn().mockRejectedValue(new TypeError("Failed to fetch")))

    await expect(api.get("/tienda/estado")).rejects.toBeInstanceOf(ErrorRed)
  })

  it("una respuesta 204 devuelve undefined", async () => {
    simularFetch(() => new Response(null, { status: 204 }))

    await expect(api.post("/auth/logout")).resolves.toBeUndefined()
  })
})
