import { MenuIcon, type LucideIcon } from "lucide-react"
import { useEffect } from "react"
import { Link, NavLink, Outlet, useLocation, useNavigate } from "react-router"

import { cerrarSesion } from "@/api/cuenta"
import { useSesion } from "@/api/sesion"
import { cn } from "@/lib/utils"
import { SECCIONES, type Seccion } from "@/paginas/admin/secciones"

/**
 * Marco del panel: en la computadora un menú lateral; en el celular pestañas abajo
 * (Inicio, Pedidos, Stock y Más), como en el prototipo.
 */
export function DisenoAdmin() {
  const usuario = useSesion((s) => s.usuario)
  const navegar = useNavigate()
  const { pathname } = useLocation()

  useEffect(() => {
    window.scrollTo(0, 0)
  }, [pathname])

  async function salir() {
    await cerrarSesion().catch(() => undefined)
    navegar("/ingresar", { replace: true })
  }

  return (
    <div className="min-h-dvh bg-[#F6F3EC] sm:flex">
      <aside className="sticky top-0 hidden h-dvh w-60 shrink-0 flex-col gap-1 border-r border-borde bg-white p-4 sm:flex">
        <Link to="/admin" className="mb-4 no-underline">
          <p className="font-heading text-xl font-semibold text-verde-900">Misky Thani's</p>
          <p className="text-xs text-muted-foreground">Panel de administración</p>
        </Link>
        <nav aria-label="Panel" className="flex flex-col gap-1">
          {SECCIONES.map((s) => (
            <EnlaceSeccion key={s.ruta} seccion={s} />
          ))}
        </nav>
        <div className="mt-auto flex flex-col gap-1 border-t border-borde pt-3 text-sm">
          <p className="truncate px-3 text-muted-foreground">{usuario?.email}</p>
          <Link to="/" className="rounded-lg px-3 py-2 font-semibold no-underline hover:bg-verde-100">
            Ver tienda
          </Link>
          <button
            type="button"
            onClick={() => void salir()}
            className="rounded-lg px-3 py-2 text-left font-semibold text-verde-900 hover:bg-verde-100"
          >
            Cerrar sesión
          </button>
        </div>
      </aside>

      <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-5 pb-24 sm:px-8 sm:py-8">
        <Outlet />
      </main>

      <nav
        aria-label="Panel"
        className="fixed inset-x-0 bottom-0 z-40 grid grid-cols-4 border-t border-borde bg-white/95 backdrop-blur sm:hidden"
      >
        {SECCIONES.filter((s) => s.enMovil).map((s) => (
          <PestanaMovil key={s.ruta} ruta={s.ruta} texto={s.enMovil!} icono={s.icono} />
        ))}
        <PestanaMovil ruta="/admin/mas" texto="Más" icono={MenuIcon} />
      </nav>
    </div>
  )
}

function EnlaceSeccion({ seccion }: { seccion: Seccion }) {
  const Icono = seccion.icono
  return (
    <NavLink
      to={seccion.ruta}
      end={seccion.ruta === "/admin"}
      className={({ isActive }) =>
        cn(
          "flex min-h-10 items-center gap-3 rounded-lg px-3 font-semibold no-underline",
          isActive ? "bg-verde-100 text-verde-900" : "text-texto hover:bg-muted",
        )
      }
    >
      <Icono aria-hidden="true" className="size-4" />
      {seccion.texto}
    </NavLink>
  )
}

function PestanaMovil({ ruta, texto, icono: Icono }: { ruta: string; texto: string; icono: LucideIcon }) {
  return (
    <NavLink
      to={ruta}
      end={ruta === "/admin"}
      className={({ isActive }) =>
        cn(
          "flex min-h-14 flex-col items-center justify-center gap-0.5 text-xs font-semibold no-underline",
          isActive ? "text-verde-700" : "text-muted-foreground",
        )
      }
    >
      <Icono aria-hidden="true" className="size-5" />
      {texto}
    </NavLink>
  )
}
