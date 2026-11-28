import { ChevronRightIcon } from "lucide-react"
import { Link, useNavigate } from "react-router"

import { cerrarSesion } from "@/api/cuenta"
import { Button } from "@/components/ui/button"
import { Encabezado } from "@/paginas/admin/componentes"
import { SECCIONES_DE_MAS } from "@/paginas/admin/secciones"

const AYUDA: Record<string, string> = {
  "/admin/productos": "Catálogo, variantes, precios",
  "/admin/clientes": "Métricas y frecuencia de compra",
  "/admin/configuracion": "Horario, pedido mínimo, listas, contraseña",
  "/": "Lo que ven tus clientes",
}

/** Pestaña "Más" del celular: lo que no cabe en las pestañas de abajo. */
export function Mas() {
  const navegar = useNavigate()
  return (
    <div className="flex flex-col gap-4">
      <Encabezado titulo="Más" />
      <ul className="flex flex-col divide-y divide-borde rounded-2xl border border-borde bg-white">
        {SECCIONES_DE_MAS.map(({ ruta, texto, icono: Icono }) => (
          <li key={ruta}>
            <Link to={ruta} className="flex min-h-14 items-center gap-3 px-4 no-underline">
              <Icono aria-hidden="true" className="size-5 text-verde-700" />
              <span className="flex-1">
                <span className="block font-semibold text-verde-900">{texto}</span>
                <span className="block text-xs text-muted-foreground">{AYUDA[ruta]}</span>
              </span>
              <ChevronRightIcon aria-hidden="true" className="size-4 text-muted-foreground" />
            </Link>
          </li>
        ))}
      </ul>
      <p className="text-xs text-muted-foreground">
        Estas secciones también funcionan en el celular, pero son más cómodas en la computadora.
      </p>
      <Button
        variant="ghost"
        className="self-start"
        onClick={() => void cerrarSesion().finally(() => navegar("/ingresar", { replace: true }))}
      >
        Cerrar sesión
      </Button>
    </div>
  )
}
