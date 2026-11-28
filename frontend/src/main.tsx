import "@fontsource-variable/dancing-script"
import "@fontsource-variable/fraunces"
import "@fontsource-variable/nunito"
import "./index.css"

import { QueryClientProvider } from "@tanstack/react-query"
import { StrictMode } from "react"
import { createRoot } from "react-dom/client"
import { RouterProvider } from "react-router"

import { clienteConsultas } from "@/app/consultas"
import { rutas } from "@/app/rutas"

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <QueryClientProvider client={clienteConsultas}>
      <RouterProvider router={rutas} />
    </QueryClientProvider>
  </StrictMode>,
)
