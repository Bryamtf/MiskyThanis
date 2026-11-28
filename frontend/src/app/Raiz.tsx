import { Outlet } from "react-router"

import { DespertarServidor } from "@/components/DespertarServidor"
import { Toaster } from "@/components/ui/sonner"

/** Todo pasa por aquí: espera al servidor, muestra la página y los avisos flotantes. */
export function Raiz() {
  return (
    <DespertarServidor>
      <Outlet />
      <Toaster />
    </DespertarServidor>
  )
}
