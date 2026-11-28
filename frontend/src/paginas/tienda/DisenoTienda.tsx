import { Link, Outlet } from "react-router"

import { EstadoTiendaChip } from "@/components/EstadoTiendaChip"

/** Marco de la tienda pública: cabecera con la marca y el estado, contenido y pie. */
export function DisenoTienda() {
  return (
    <div className="flex min-h-dvh flex-col">
      <header className="border-b border-borde bg-white/80 backdrop-blur">
        <div className="mx-auto flex max-w-5xl flex-wrap items-center justify-between gap-3 px-4 py-3">
          <Link to="/" className="font-heading text-2xl font-semibold text-verde-900 no-underline">
            Misky Thani's
          </Link>
          <EstadoTiendaChip />
        </div>
      </header>

      <main className="mx-auto w-full max-w-5xl flex-1 px-4 py-8">
        <Outlet />
      </main>

      <footer className="border-t border-borde px-4 py-6 text-center text-sm text-muted-foreground">
        <p className="font-script text-xl text-durazno">Unidos en familia, unidos en cada cucharada</p>
        <p className="mt-1">Chiclayo · José Leonardo Ortiz · La Victoria</p>
      </footer>
    </div>
  )
}
