import { QueryClient, QueryClientProvider } from "@tanstack/react-query"
import { render, screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { createMemoryRouter, RouterProvider } from "react-router"
import { beforeEach, describe, expect, it, vi } from "vitest"

import { olvidarSesion } from "@/api/sesion"
import { useCarrito } from "@/estado/carrito"
import { Checkout } from "@/paginas/tienda/checkout/Checkout"
import { claveWhatsappPendiente } from "@/paginas/tienda/checkout/solicitud"

const CARRITO_VALIDO = {
  items: [
    {
      varianteId: 7,
      productoId: 1,
      producto: "Yogurt de fresa",
      slug: "fresa",
      variante: "1 L",
      miniatura: null,
      precioUnitario: 15,
      cantidad: 2,
      subtotal: 30,
      disponibilidad: "DISPONIBLE",
      problemas: [],
    },
  ],
  subtotal: 30,
  total: 30,
  pedidoMinimo: 0,
  cumplePedidoMinimo: true,
  tiendaAbierta: true,
  proximaApertura: null,
  maximoPorProducto: 10,
  valido: true,
}

const PEDIDO_CREADO = {
  codigo: "YG-000042",
  total: 30,
  whatsappUrl: "https://wa.me/51900000001?text=Hola",
  tokenSeguimiento: "tok-123",
  seguimientoUrl: "http://localhost:5173/seguimiento/tok-123",
  sesion: null,
}

/** Backend falso: responde según el método y la ruta; `pedidos` decide la respuesta del POST. */
function simularBackend(pedidos: () => Response = () => Response.json(PEDIDO_CREADO, { status: 201 })) {
  const enviados: { cuerpo: unknown; encabezados: Record<string, string> }[] = []
  vi.stubGlobal(
    "fetch",
    vi.fn(async (url: string, init: RequestInit) => {
      const ruta = `${init.method ?? "GET"} ${new URL(url).pathname.replace("/api/v1", "")}`
      switch (ruta) {
        case "GET /tienda/estado":
          return Response.json({ abierta: true, motivo: "ABIERTA_MANUAL", pedidoMinimo: 0, whatsappTienda: null })
        case "GET /distritos":
          return Response.json([{ id: 1, nombre: "Chiclayo", activo: true }])
        case "POST /carrito/validar":
          return Response.json(CARRITO_VALIDO)
        case "GET /antispam/formulario":
          return Response.json({ token: "123.firma", expiraEn: new Date(Date.now() + 7_200_000).toISOString() })
        case "POST /pedidos":
          enviados.push({
            cuerpo: JSON.parse(init.body as string),
            encabezados: init.headers as Record<string, string>,
          })
          return pedidos()
        default:
          return Response.json({ status: 404, codigo: "NO_ENCONTRADO" }, { status: 404 })
      }
    }),
  )
  return enviados
}

function abrirCheckout() {
  const router = createMemoryRouter(
    [
      { path: "/checkout", element: <Checkout /> },
      { path: "/carrito", element: <p>Pantalla del carrito</p> },
      { path: "/pedido-enviado/:token", element: <p>Pantalla de pedido enviado</p> },
    ],
    { initialEntries: ["/checkout"] },
  )
  const consultas = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={consultas}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  )
  return router
}

async function llenarFormulario() {
  const usuario = userEvent.setup()
  await usuario.type(screen.getByLabelText(/^Nombre/), "Ana Torres")
  await usuario.type(screen.getByLabelText(/^Celular/), "987 654 321")
  await screen.findByRole("option", { name: "Chiclayo" })
  await usuario.selectOptions(screen.getByLabelText(/^Distrito/), "1")
  await usuario.type(screen.getByLabelText(/^Dirección/), "Av. Balta 123")
  return usuario
}

beforeEach(() => {
  olvidarSesion()
  sessionStorage.clear()
  useCarrito.setState({
    items: [
      {
        varianteId: 7,
        cantidad: 2,
        producto: "Yogurt de fresa",
        variante: "1 L",
        precio: 15,
        slug: "fresa",
        miniatura: null,
      },
    ],
  })
})

describe("checkout", () => {
  it("envía el pedido con el total visto y el token anti-spam, y pasa a la pantalla de enviado", async () => {
    const enviados = simularBackend()
    const router = abrirCheckout()
    const usuario = await llenarFormulario()

    await usuario.click(await screen.findByRole("button", { name: /Enviar pedido por WhatsApp/ }))

    await screen.findByText("Pantalla de pedido enviado")
    expect(router.state.location.pathname).toBe("/pedido-enviado/tok-123")
    expect(enviados[0].cuerpo).toMatchObject({
      items: [{ varianteId: 7, cantidad: 2 }],
      totalEsperado: 30,
      nombre: "Ana Torres",
      telefono: "+51987654321",
      distritoId: 1,
      direccion: "Av. Balta 123",
    })
    expect(enviados[0].encabezados["X-Formulario"]).toBe("123.firma")
    expect(useCarrito.getState().items).toEqual([])
    // La pantalla siguiente abrirá WhatsApp con este enlace (una sola vez).
    expect(sessionStorage.getItem(claveWhatsappPendiente("tok-123"))).toBe(PEDIDO_CREADO.whatsappUrl)
  })

  it("no envía si faltan datos y marca cada campo", async () => {
    const enviados = simularBackend()
    abrirCheckout()
    const usuario = userEvent.setup()

    await usuario.click(await screen.findByRole("button", { name: /Enviar pedido por WhatsApp/ }))

    await screen.findByText("Escribe tu nombre")
    const errores = screen.getAllByRole("alert").map((alerta) => alerta.textContent)
    expect(errores).toEqual(["Escribe tu nombre", "Escribe tu celular", "Elige tu distrito"])
    // Cada error queda unido a su campo para los lectores de pantalla.
    expect(screen.getByLabelText(/^Nombre/)).toHaveAccessibleDescription("Escribe tu nombre")
    expect(enviados).toHaveLength(0)
  })

  it("si el correo ya tiene cuenta, lo dice en el campo y no pierde el carrito", async () => {
    simularBackend(() =>
      Response.json(
        { status: 409, codigo: "EMAIL_YA_REGISTRADO", detail: "Ya existe una cuenta con ese correo." },
        { status: 409 },
      ),
    )
    abrirCheckout()
    const usuario = await llenarFormulario()
    await usuario.type(screen.getByLabelText(/^Correo/), "ana@correo.com")
    await usuario.click(screen.getByRole("checkbox", { name: /Crear mi cuenta/ }))
    await usuario.type(await screen.findByLabelText(/^Contraseña/), "clave12345")

    await usuario.click(screen.getByRole("button", { name: /Enviar pedido por WhatsApp/ }))

    expect(await screen.findByText(/Ya existe una cuenta con ese correo. Inicia sesión/)).toBeInTheDocument()
    expect(useCarrito.getState().items).toHaveLength(1)
  })

  it("si cambió un precio, vuelve al carrito para revisarlo", async () => {
    simularBackend(() =>
      Response.json(
        { status: 409, codigo: "PRECIOS_CAMBIARON", detail: "Algunos precios cambiaron." },
        { status: 409 },
      ),
    )
    const router = abrirCheckout()
    const usuario = await llenarFormulario()

    await usuario.click(screen.getByRole("button", { name: /Enviar pedido por WhatsApp/ }))

    await waitFor(() => expect(router.state.location.pathname).toBe("/carrito"))
    expect(useCarrito.getState().items).toHaveLength(1)
  })
})
