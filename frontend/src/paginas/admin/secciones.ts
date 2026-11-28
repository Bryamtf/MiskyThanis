import {
  BoxesIcon,
  ClipboardListIcon,
  HomeIcon,
  PackageIcon,
  SettingsIcon,
  StoreIcon,
  UsersIcon,
  type LucideIcon,
} from "lucide-react"

export interface Seccion {
  ruta: string
  texto: string
  icono: LucideIcon
  /** Pestañas de abajo en el celular (las demás van en "Más"). */
  enMovil?: string
}

export const SECCIONES: Seccion[] = [
  { ruta: "/admin", texto: "Resumen", icono: HomeIcon, enMovil: "Inicio" },
  { ruta: "/admin/pedidos", texto: "Pedidos", icono: ClipboardListIcon, enMovil: "Pedidos" },
  { ruta: "/admin/productos", texto: "Productos", icono: PackageIcon },
  { ruta: "/admin/stock", texto: "Stock", icono: BoxesIcon, enMovil: "Stock" },
  { ruta: "/admin/clientes", texto: "Clientes", icono: UsersIcon },
  { ruta: "/admin/configuracion", texto: "Configuración", icono: SettingsIcon },
]

/** Para "Más" en el celular: las secciones sin pestaña propia, y volver a la tienda. */
export const SECCIONES_DE_MAS: Seccion[] = [
  ...SECCIONES.filter((s) => !s.enMovil),
  { ruta: "/", texto: "Ver tienda", icono: StoreIcon },
]
