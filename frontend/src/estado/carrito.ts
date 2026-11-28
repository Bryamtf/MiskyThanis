import { create } from "zustand"
import { createJSONStorage, persist } from "zustand/middleware"

import type { LineaCarrito } from "@/api/pedidos"

/** Igual que el backend (VistasPedidos.MAX_UNIDADES_POR_VARIANTE). */
export const MAX_UNIDADES = 10

/** Igual que el backend (VistasPedidos.MAX_PRODUCTOS). */
export const MAX_PRODUCTOS = 30

/**
 * Una línea del carrito. Guarda una copia de lo que se vio al agregarla para mostrarla
 * al instante; el precio y la disponibilidad reales los da siempre `/carrito/validar`.
 */
export interface ItemCarrito {
  varianteId: number
  cantidad: number
  producto: string
  variante: string
  precio: number
  slug: string
  miniatura: string | null
}

interface EstadoCarrito {
  items: ItemCarrito[]
  /** Suma unidades (sin pasar de {@link MAX_UNIDADES}). Devuelve false si no se pudo agregar. */
  agregar: (item: Omit<ItemCarrito, "cantidad">, cantidad?: number) => boolean
  /** Fija la cantidad; 0 quita la línea. */
  cambiarCantidad: (varianteId: number, cantidad: number) => void
  quitar: (varianteId: number) => void
  vaciar: () => void
}

export const useCarrito = create<EstadoCarrito>()(
  persist(
    (set, get) => ({
      items: [],

      agregar: (item, cantidad = 1) => {
        const actual = get().items.find((i) => i.varianteId === item.varianteId)
        if (!actual && get().items.length >= MAX_PRODUCTOS) return false
        const nueva = Math.min((actual?.cantidad ?? 0) + cantidad, MAX_UNIDADES)
        if (actual && nueva === actual.cantidad) return false
        set((estado) => ({
          items: actual
            ? estado.items.map((i) => (i.varianteId === item.varianteId ? { ...i, ...item, cantidad: nueva } : i))
            : [...estado.items, { ...item, cantidad: nueva }],
        }))
        return true
      },

      cambiarCantidad: (varianteId, cantidad) => {
        if (cantidad <= 0) {
          get().quitar(varianteId)
          return
        }
        set((estado) => ({
          items: estado.items.map((i) =>
            i.varianteId === varianteId ? { ...i, cantidad: Math.min(cantidad, MAX_UNIDADES) } : i,
          ),
        }))
      },

      quitar: (varianteId) => set((estado) => ({ items: estado.items.filter((i) => i.varianteId !== varianteId) })),

      vaciar: () => set({ items: [] }),
    }),
    {
      name: "misky-carrito",
      version: 1,
      // Si el navegador no deja guardar (modo privado, almacenamiento lleno), el carrito
      // igual funciona mientras la pestaña esté abierta.
      storage: createJSONStorage(() => localStorage),
    },
  ),
)

/** Lo que se manda al backend: solo variante y cantidad. */
export function lineasDelCarrito(items: ItemCarrito[]): LineaCarrito[] {
  return items.map((i) => ({ varianteId: i.varianteId, cantidad: i.cantidad }))
}

export function unidadesEnCarrito(items: ItemCarrito[]): number {
  return items.reduce((suma, i) => suma + i.cantidad, 0)
}
