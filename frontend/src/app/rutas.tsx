import { lazy, Suspense, type ComponentType } from "react"
import { createBrowserRouter } from "react-router"

import { Raiz } from "@/app/Raiz"
import { Skeleton } from "@/components/ui/skeleton"
import { NoEncontrado } from "@/paginas/NoEncontrado"
import { Carrito } from "@/paginas/tienda/carrito/Carrito"
import { DisenoTienda } from "@/paginas/tienda/DisenoTienda"
import { Inicio } from "@/paginas/tienda/Inicio"
import { Producto } from "@/paginas/tienda/producto/Producto"

/**
 * Una pantalla que se descarga aparte, solo al entrar: quien mira el catálogo no baja los
 * formularios (Zod, React Hook Form), los diálogos ni el panel.
 */
function diferida(importar: () => Promise<ComponentType>) {
  const Pantalla = lazy(async () => ({ default: await importar() }))
  return (
    <Suspense fallback={<Skeleton className="mx-auto h-96 max-w-lg rounded-2xl" />}>
      <Pantalla />
    </Suspense>
  )
}

export const rutas = createBrowserRouter([
  {
    element: <Raiz />,
    children: [
      {
        element: <DisenoTienda />,
        children: [
          // Tienda
          { index: true, element: <Inicio /> },
          { path: "producto/:slug", element: <Producto /> },
          { path: "carrito", element: <Carrito /> },
          {
            path: "checkout",
            element: diferida(async () => (await import("@/paginas/tienda/checkout/Checkout")).Checkout),
          },
          {
            path: "pedido-enviado/:token",
            element: diferida(async () => (await import("@/paginas/tienda/seguimiento/PedidoEnviado")).PedidoEnviado),
          },
          {
            path: "seguimiento",
            element: diferida(
              async () => (await import("@/paginas/tienda/seguimiento/ConsultarPedido")).ConsultarPedido,
            ),
          },
          {
            // El enlace secreto que va en el mensaje de WhatsApp (backend: TextosPedido.seguimientoUrl).
            path: "seguimiento/:token",
            element: diferida(async () => (await import("@/paginas/tienda/seguimiento/Seguimiento")).Seguimiento),
          },

          // Cuenta. Las rutas de los enlaces de correo las arma el backend (CorreosDeCuenta).
          { path: "ingresar", element: diferida(async () => (await import("@/paginas/cuenta/Ingresar")).Ingresar) },
          { path: "registro", element: diferida(async () => (await import("@/paginas/cuenta/Registro")).Registro) },
          {
            path: "olvide-password",
            element: diferida(async () => (await import("@/paginas/cuenta/OlvidePassword")).OlvidePassword),
          },
          {
            path: "restablecer-password",
            element: diferida(async () => (await import("@/paginas/cuenta/RestablecerPassword")).RestablecerPassword),
          },
          {
            path: "verificar-email",
            element: diferida(async () => (await import("@/paginas/cuenta/VerificarEmail")).VerificarEmail),
          },
          {
            path: "cuenta",
            element: diferida(async () => (await import("@/paginas/cuenta/mi-cuenta/MiCuenta")).MiCuenta),
          },

          { path: "*", element: <NoEncontrado /> },
        ],
      },
      { path: "admin/*", element: diferida(async () => (await import("@/paginas/admin/AdminApp")).default) },
    ],
  },
])
