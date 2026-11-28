import { screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it } from "vitest"

import { guardarSesion, olvidarSesion } from "@/api/sesion"
import type { ClienteDetalleAdmin } from "@/api/tipos"
import { DetalleCliente } from "@/paginas/admin/clientes/DetalleCliente"
import { BotonCancelar, BotonConfirmar } from "@/paginas/admin/pedidos/AccionesPedido"
import { RequiereAdmin } from "@/paginas/admin/RequiereAdmin"
import { Stock } from "@/paginas/admin/stock/Stock"
import { montar, problema, sesionDe, simularApi, USUARIO_CLIENTE } from "@/pruebas/utilidades"

const ADMIN = { ...USUARIO_CLIENTE, id: 1, nombre: "Admin", email: "admin@misky.pe", rol: "ADMIN" as const }

beforeEach(() => guardarSesion(sesionDe(ADMIN)))

describe("acceso al panel", () => {
  it("un cliente ve que no tiene acceso", () => {
    guardarSesion(sesionDe(USUARIO_CLIENTE))
    montar([{ path: "/admin", element: <RequiereAdmin>Panel</RequiereAdmin> }], "/admin")

    expect(screen.getByText("No tienes acceso")).toBeInTheDocument()
    expect(screen.queryByText("Panel")).not.toBeInTheDocument()
  })

  it("sin sesión lleva al login y vuelve al panel", async () => {
    olvidarSesion()
    const router = montar(
      [
        { path: "/admin", element: <RequiereAdmin>Panel</RequiereAdmin> },
        { path: "/ingresar", element: <p>Login</p> },
      ],
      "/admin",
    )

    expect(await screen.findByText("Login")).toBeInTheDocument()
    expect(router.state.location.search).toBe("?volver=%2Fadmin")
  })

  it("el admin entra", () => {
    montar([{ path: "/admin", element: <RequiereAdmin>Panel</RequiereAdmin> }], "/admin")
    expect(screen.getByText("Panel")).toBeInTheDocument()
  })
})

const PENDIENTE = { id: 42, codigo: "YG-000042", estado: "PENDIENTE" as const, stockSuficiente: true }

describe("acciones sobre un pedido", () => {
  it("confirmar pregunta antes y solo entonces descuenta el stock", async () => {
    const recibidas = simularApi((clave) =>
      clave === "POST /admin/pedidos/42/confirmar" ? Response.json({ ...PENDIENTE, estado: "CONFIRMADO" }) : undefined,
    )
    montar([{ path: "/", element: <BotonConfirmar pedido={PENDIENTE} /> }], "/")
    const usuario = userEvent.setup()

    await usuario.click(screen.getByRole("button", { name: "Confirmar" }))
    expect(await screen.findByText("¿Confirmar YG-000042?")).toBeInTheDocument()
    expect(recibidas).toHaveLength(0) // todavía nada

    await usuario.click(screen.getByRole("button", { name: "No" }))
    expect(recibidas).toHaveLength(0)

    await usuario.click(screen.getByRole("button", { name: "Confirmar" }))
    await usuario.click(await screen.findByRole("button", { name: "Sí, confirmar" }))
    await waitFor(() => expect(recibidas.map((r) => r.ruta)).toEqual(["/admin/pedidos/42/confirmar"]))
  })

  it("avisa antes de confirmar si ya no alcanza el stock", async () => {
    simularApi(() => undefined)
    montar([{ path: "/", element: <BotonConfirmar pedido={{ ...PENDIENTE, stockSuficiente: false }} /> }], "/")

    await userEvent.setup().click(screen.getByRole("button", { name: "Confirmar" }))

    expect(await screen.findByText(/Ya no hay stock suficiente/)).toBeInTheDocument()
  })

  it("cancelar en camino pide el motivo y qué pasa con el producto", async () => {
    const recibidas = simularApi((clave) =>
      clave === "POST /admin/pedidos/42/cancelar" ? Response.json({ ...PENDIENTE, estado: "CANCELADO" }) : undefined,
    )
    montar([{ path: "/", element: <BotonCancelar pedido={{ ...PENDIENTE, estado: "EN_CAMINO" }} /> }], "/")
    const usuario = userEvent.setup()

    await usuario.click(screen.getByRole("button", { name: "Cancelar pedido" }))
    const confirmar = await screen.findByRole("button", { name: "Confirmar cancelación" })
    expect(confirmar).toBeDisabled() // sin motivo no se puede

    await usuario.type(screen.getByLabelText("Motivo de cancelación"), "Se cayó en el camino")
    await usuario.click(screen.getByLabelText("Se perdió: registrar como merma"))
    await usuario.click(confirmar)

    await waitFor(() => expect(recibidas[0].cuerpo).toEqual({ motivo: "Se cayó en el camino", accionStock: "MERMA" }))
  })

  it("cancelar un pendiente no pregunta por el stock", async () => {
    simularApi(() => undefined)
    montar([{ path: "/", element: <BotonCancelar pedido={PENDIENTE} /> }], "/")

    await userEvent.setup().click(screen.getByRole("button", { name: "Cancelar pedido" }))

    expect(await screen.findByText("Todavía no se descontó stock.")).toBeInTheDocument()
    expect(screen.queryByLabelText("Regresa al stock")).not.toBeInTheDocument()
  })
})

describe("stock", () => {
  it("los toques de + se guardan como un solo ajuste", async () => {
    const recibidas = simularApi((clave) => {
      if (clave === "GET /admin/stock")
        return Response.json([
          {
            varianteId: 7,
            productoId: 1,
            producto: "Yogurt de fresa",
            variante: "1 L",
            sku: "YG-FRESA-1L",
            miniatura: null,
            stock: 5,
            stockMinimo: 2,
            vendible: true,
          },
        ])
      if (clave === "POST /admin/variantes/7/stock")
        return Response.json({ id: 1, tipo: "AJUSTE", cantidad: 3, stockResultante: 8 }, { status: 201 })
      return undefined
    })
    montar([{ path: "/admin/stock", element: <Stock /> }], "/admin/stock")
    const usuario = userEvent.setup()

    const mas = await screen.findByRole("button", { name: "Una más de Yogurt de fresa · 1 L" })
    await usuario.click(mas)
    await usuario.click(mas)
    await usuario.click(mas)
    expect(recibidas.filter((r) => r.metodo === "POST")).toHaveLength(0) // aún no se guarda

    await usuario.click(screen.getByRole("button", { name: "Guardar +3" }))

    await waitFor(() => {
      const enviados = recibidas.filter((r) => r.metodo === "POST")
      expect(enviados).toHaveLength(1)
      expect(enviados[0].cuerpo).toMatchObject({ tipo: "AJUSTE", cantidad: 3 })
    })
  })
})

describe("cambiar el celular de un cliente", () => {
  const CLIENTE = {
    id: 9,
    telefono: "+51911111111",
    nombre: "Ana Torres",
    distritoId: null,
    distrito: null,
    direccion: null,
    referencia: null,
    usuarioId: null,
    usuarioPendienteId: null,
    emailCuenta: null,
    ultimoPedidoEn: null,
    creadoEn: "2026-11-01T15:00:00Z",
    metricas: null,
  } satisfies ClienteDetalleAdmin

  it("si el celular es de otro cliente, ofrece unir los historiales", async () => {
    const recibidas = simularApi((clave, cuerpo) => {
      if (clave === "GET /admin/clientes/9") return Response.json(CLIENTE)
      if (clave === "PUT /admin/clientes/9/telefono") {
        return (cuerpo as { unir: boolean }).unir
          ? Response.json({ ...CLIENTE, telefono: "+51922222222" })
          : problema(409, "TELEFONO_EN_USO", "Ese celular ya es de otro cliente.", { clienteId: 3, nombre: "Ana T." })
      }
      if (clave.startsWith("GET /admin/pedidos"))
        return Response.json({ contenido: [], pagina: 0, tamano: 20, totalElementos: 0, totalPaginas: 0 })
      if (clave === "GET /distritos") return Response.json([])
      return undefined
    })
    montar([{ path: "/admin/clientes/:id", element: <DetalleCliente /> }], "/admin/clientes/9")
    const usuario = userEvent.setup()

    await usuario.click(await screen.findByRole("button", { name: "Cambiar celular" }))
    await usuario.type(screen.getByLabelText(/^Celular nuevo/), "922 222 222")
    await usuario.click(screen.getByRole("button", { name: "Cambiar celular" }))

    expect(await screen.findByText(/Ese celular ya es de/)).toBeInTheDocument()
    await usuario.click(screen.getByRole("button", { name: "Unir historiales" }))

    await waitFor(() => {
      const cambios = recibidas.filter((r) => r.ruta === "/admin/clientes/9/telefono").map((r) => r.cuerpo)
      expect(cambios).toEqual([
        { telefono: "+51922222222", unir: false },
        { telefono: "+51922222222", unir: true },
      ])
    })
  })
})
