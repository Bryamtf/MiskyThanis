import { useQuery } from "@tanstack/react-query"
import { ShoppingBagIcon, UserRoundIcon } from "lucide-react"
import { useEffect } from "react"
import { Link, NavLink, Outlet, useLocation } from "react-router"

import { useSesion } from "@/api/sesion"
import { consultaEstadoTienda } from "@/api/tienda"
import { EstadoTiendaChip } from "@/components/EstadoTiendaChip"
import { AvisoTiendaCerrada } from "@/components/tienda/AvisoTiendaCerrada"
import { BarraCarrito } from "@/components/tienda/BarraCarrito"
import { unidadesEnCarrito, useCarrito } from "@/estado/carrito"
import { celularVisible } from "@/lib/formato"
import { cn } from "@/lib/utils"
import { enlaceWhatsapp } from "@/lib/whatsapp"

/** Marco de la tienda pública: cabecera, aviso de tienda cerrada, contenido, pie y barra del carrito. */
export function DisenoTienda() {
  const unidades = useCarrito((estado) => unidadesEnCarrito(estado.items))
  const { data: estado } = useQuery(consultaEstadoTienda)
  const sesion = useSesion()
  useIrArribaAlNavegar()

  return (
    <div className="flex min-h-dvh flex-col">
      <header className="sticky top-0 z-30 border-b border-borde bg-white/90 backdrop-blur">
        <div className="mx-auto flex max-w-5xl items-center justify-between gap-3 px-4 py-2.5">
          <Link to="/" className="font-heading text-2xl font-semibold text-verde-900 no-underline">
            Misky Thani's
          </Link>
          <nav aria-label="Principal" className="flex items-center gap-1 text-sm font-semibold">
            <EnlaceNav to="/seguimiento" className="hidden sm:inline-flex">
              Seguir mi pedido
            </EnlaceNav>
            {sesion.estado === "autenticado" && sesion.usuario ? (
              <EnlaceNav to={sesion.usuario.rol === "ADMIN" ? "/admin" : "/cuenta"} className="inline-flex gap-1.5">
                <UserRoundIcon aria-hidden="true" className="size-4" />
                <span className="max-w-24 truncate">
                  {sesion.usuario.rol === "ADMIN" ? "Panel" : sesion.usuario.nombre.split(" ")[0]}
                </span>
              </EnlaceNav>
            ) : sesion.estado === "anonimo" ? (
              <EnlaceNav to="/ingresar" className="inline-flex">
                Iniciar sesión
              </EnlaceNav>
            ) : null}
            <NavLink
              to="/carrito"
              aria-label={unidades ? `Mi pedido: ${unidades} productos` : "Mi pedido"}
              className={({ isActive }) =>
                cn(
                  "relative inline-flex size-11 items-center justify-center rounded-full text-verde-900 hover:bg-verde-100",
                  isActive && "bg-verde-100",
                )
              }
            >
              <ShoppingBagIcon aria-hidden="true" className="size-5" />
              {unidades > 0 && (
                <span className="absolute top-0.5 right-0.5 flex min-w-5 items-center justify-center rounded-full bg-fresa px-1 text-xs leading-5 font-bold text-white">
                  {unidades}
                </span>
              )}
            </NavLink>
          </nav>
        </div>
      </header>
      <AvisoTiendaCerrada />

      <main className="mx-auto w-full max-w-5xl flex-1 px-4 py-6 pb-28 sm:py-10 sm:pb-10">
        <Outlet />
      </main>

      <footer className="border-t border-borde px-4 py-8 pb-28 text-center text-sm text-muted-foreground sm:pb-8">
        <p className="font-heading text-lg font-semibold text-verde-900">Misky Thani's</p>
        <p className="font-script text-xl text-durazno">Unidos en familia, unidos en cada cucharada</p>
        <div className="mt-2 flex flex-col items-center gap-1">
          <EstadoTiendaChip />
          <p>Delivery en Chiclayo, José Leonardo Ortiz y La Victoria · Pedidos por WhatsApp</p>
          {estado?.whatsappTienda && (
            <a href={enlaceWhatsapp(estado.whatsappTienda)} target="_blank" rel="noopener">
              WhatsApp: +51 {celularVisible(estado.whatsappTienda)}
            </a>
          )}
          <Link to="/seguimiento" className="sm:hidden">
            Seguir mi pedido
          </Link>
        </div>
      </footer>

      <BarraCarrito />
    </div>
  )
}

function EnlaceNav({ to, className, children }: { to: string; className?: string; children: React.ReactNode }) {
  return (
    <NavLink
      to={to}
      className={({ isActive }) =>
        cn(
          "min-h-11 items-center rounded-full px-3 text-verde-900 no-underline hover:bg-verde-100",
          isActive && "bg-verde-100",
          className,
        )
      }
    >
      {children}
    </NavLink>
  )
}

/** Al cambiar de página se vuelve arriba (salvo los saltos a una sección, como #catalogo). */
function useIrArribaAlNavegar() {
  const { pathname, hash } = useLocation()
  useEffect(() => {
    if (hash) {
      document.getElementById(hash.slice(1))?.scrollIntoView()
      return
    }
    window.scrollTo(0, 0)
  }, [pathname, hash])
}
