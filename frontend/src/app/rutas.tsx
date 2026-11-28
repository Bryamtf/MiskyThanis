import { lazy, Suspense, type ReactNode } from "react"
import { createBrowserRouter } from "react-router"

import { Raiz } from "@/app/Raiz"
import { Skeleton } from "@/components/ui/skeleton"
import { NoEncontrado } from "@/paginas/NoEncontrado"
import { Carrito } from "@/paginas/tienda/carrito/Carrito"
import { DisenoTienda } from "@/paginas/tienda/DisenoTienda"
import { Inicio } from "@/paginas/tienda/Inicio"
import { Producto } from "@/paginas/tienda/producto/Producto"

/*
 * Se descargan aparte, solo al entrar: quien mira el catálogo no baja los formularios
 * (Zod, React Hook Form), los diálogos ni el panel.
 */
const AdminApp = lazy(() => import("@/paginas/admin/AdminApp"))
const Checkout = lazy(() => import("@/paginas/tienda/checkout/Checkout").then((m) => ({ default: m.Checkout })))
const ConsultarPedido = lazy(() =>
  import("@/paginas/tienda/seguimiento/ConsultarPedido").then((m) => ({ default: m.ConsultarPedido })),
)
const PedidoEnviado = lazy(() =>
  import("@/paginas/tienda/seguimiento/PedidoEnviado").then((m) => ({ default: m.PedidoEnviado })),
)
const Seguimiento = lazy(() =>
  import("@/paginas/tienda/seguimiento/Seguimiento").then((m) => ({ default: m.Seguimiento })),
)

function Diferida({ children }: { children: ReactNode }) {
  return <Suspense fallback={<Skeleton className="mx-auto h-96 max-w-lg rounded-2xl" />}>{children}</Suspense>
}

export const rutas = createBrowserRouter([
  {
    element: <Raiz />,
    children: [
      {
        element: <DisenoTienda />,
        children: [
          { index: true, element: <Inicio /> },
          { path: "producto/:slug", element: <Producto /> },
          { path: "carrito", element: <Carrito /> },
          {
            path: "checkout",
            element: (
              <Diferida>
                <Checkout />
              </Diferida>
            ),
          },
          {
            path: "pedido-enviado/:token",
            element: (
              <Diferida>
                <PedidoEnviado />
              </Diferida>
            ),
          },
          {
            path: "seguimiento",
            element: (
              <Diferida>
                <ConsultarPedido />
              </Diferida>
            ),
          },
          // El enlace secreto que va en el mensaje de WhatsApp (backend: TextosPedido.seguimientoUrl).
          {
            path: "seguimiento/:token",
            element: (
              <Diferida>
                <Seguimiento />
              </Diferida>
            ),
          },
          { path: "*", element: <NoEncontrado /> },
        ],
      },
      {
        path: "admin/*",
        element: (
          <Suspense fallback={<div className="min-h-dvh bg-background" />}>
            <AdminApp />
          </Suspense>
        ),
      },
    ],
  },
])
