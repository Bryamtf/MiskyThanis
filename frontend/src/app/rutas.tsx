import { lazy, Suspense } from "react"
import { createBrowserRouter } from "react-router"

import { Raiz } from "@/app/Raiz"
import { NoEncontrado } from "@/paginas/NoEncontrado"
import { DisenoTienda } from "@/paginas/tienda/DisenoTienda"
import { Inicio } from "@/paginas/tienda/Inicio"

/** El panel se descarga solo al entrar a /admin. */
const AdminApp = lazy(() => import("@/paginas/admin/AdminApp"))

export const rutas = createBrowserRouter([
  {
    element: <Raiz />,
    children: [
      {
        element: <DisenoTienda />,
        children: [
          { index: true, element: <Inicio /> },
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
