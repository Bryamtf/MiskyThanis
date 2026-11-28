import type { SeguimientoVista } from "@/api/tipos"
import { soles } from "@/lib/formato"

/** Detalle de productos y total de un pedido ya creado. */
export function ResumenItems({ pedido }: { pedido: SeguimientoVista }) {
  return (
    <div className="flex flex-col gap-2">
      <ul className="flex flex-col gap-2 text-sm">
        {pedido.items.map((item) => (
          <li key={item.varianteId} className="flex justify-between gap-3">
            <span>
              {item.cantidad} × {item.producto}
              {item.variante ? ` (${item.variante})` : ""}
            </span>
            <span className="tabular-nums">{soles(item.subtotal)}</span>
          </li>
        ))}
      </ul>
      <div className="flex justify-between border-t border-borde pt-2 font-bold">
        <span>Total</span>
        <span className="tabular-nums">{soles(pedido.total)}</span>
      </div>
      <p className="text-xs text-muted-foreground">Delivery a coordinar por WhatsApp · {pedido.distrito}</p>
    </div>
  )
}
