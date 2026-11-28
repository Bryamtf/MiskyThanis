import { screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it } from "vitest"

import { guardarSesion, obtenerToken, useSesion } from "@/api/sesion"
import { useCarrito } from "@/estado/carrito"
import { MiCuenta } from "@/paginas/cuenta/mi-cuenta/MiCuenta"
import { montar, sesionDe, simularApi, USUARIO_CLIENTE } from "@/pruebas/utilidades"

const PEDIDOS = {
  contenido: [
    {
      codigo: "YG-000042",
      estado: "ENTREGADO",
      total: 30,
      unidades: 2,
      primerProducto: "Yogurt de fresa (1 L)",
      productos: 2,
      creadoEn: "2026-11-20T15:00:00Z",
    },
  ],
  pagina: 0,
  tamano: 10,
  totalElementos: 1,
  totalPaginas: 1,
}

function backend(contacto: Record<string, unknown>) {
  return simularApi((clave) => {
    switch (clave) {
      case "GET /me/pedidos":
        return Response.json(PEDIDOS)
      case "GET /me/contacto":
        return Response.json(contacto)
      case "GET /distritos":
        return Response.json([{ id: 1, nombre: "Chiclayo", activo: true }])
      case "GET /tienda/estado":
        return Response.json({ abierta: true, motivo: "EN_HORARIO", pedidoMinimo: 0, whatsappTienda: "+51951533264" })
      case "POST /auth/logout":
        return new Response(null, { status: 204 })
      default:
        return undefined
    }
  })
}

const CONTACTO_ENLAZADO = {
  telefono: "+51987654321",
  nombre: "Ana Torres",
  distritoId: 1,
  distrito: "Chiclayo",
  direccion: "Av. Balta 123",
  referencia: null,
  unionPendiente: false,
}

beforeEach(() => {
  guardarSesion(sesionDe(USUARIO_CLIENTE))
  useCarrito.setState({
    items: [{ varianteId: 7, cantidad: 1, producto: "Yogurt", variante: "", precio: 5, slug: "y", miniatura: null }],
  })
})

describe("Mi cuenta", () => {
  it("muestra pedidos, datos, dirección y el aviso de correo sin confirmar", async () => {
    backend(CONTACTO_ENLAZADO)
    montar([{ path: "/cuenta", element: <MiCuenta /> }], "/cuenta")

    expect(await screen.findByText("YG-000042")).toBeInTheDocument()
    expect(screen.getByText("Entregado")).toBeInTheDocument()
    expect(screen.getByText(/Confirma tu correo/)).toBeInTheDocument()
    expect(await screen.findByText("+51 987 654 321")).toBeInTheDocument()
    expect(await screen.findByDisplayValue("Av. Balta 123")).toBeInTheDocument()
  })

  it("si la cuenta espera unir su historial, todavía no deja guardar la dirección", async () => {
    backend({ ...CONTACTO_ENLAZADO, nombre: null, distritoId: null, direccion: null, unionPendiente: true })
    montar([{ path: "/cuenta", element: <MiCuenta /> }], "/cuenta")

    expect(await screen.findByText(/Podrás guardar tu dirección cuando confirmemos/)).toBeInTheDocument()
    expect(screen.queryByRole("button", { name: "Guardar dirección" })).not.toBeInTheDocument()
  })

  it("al cerrar sesión olvida la cuenta pero deja el carrito", async () => {
    const recibidas = backend(CONTACTO_ENLAZADO)
    const router = montar(
      [
        { path: "/cuenta", element: <MiCuenta /> },
        { path: "/", element: <p>Portada</p> },
      ],
      "/cuenta",
    )

    await userEvent.setup().click(await screen.findByRole("button", { name: "Cerrar sesión" }))

    await waitFor(() => expect(router.state.location.pathname).toBe("/"))
    expect(recibidas.some((r) => r.ruta === "/auth/logout")).toBe(true)
    expect(obtenerToken()).toBeNull()
    expect(useSesion.getState().estado).toBe("anonimo")
    expect(useCarrito.getState().items).toHaveLength(1)
  })
})
