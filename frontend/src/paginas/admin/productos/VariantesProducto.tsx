import { zodResolver } from "@hookform/resolvers/zod"
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { PlusIcon } from "lucide-react"
import { useState } from "react"
import { useForm } from "react-hook-form"
import { Link } from "react-router"
import { toast } from "sonner"
import { z } from "zod"

import { activarVariante, claveAdmin, consultaLista, crearVariante, editarVariante } from "@/api/admin"
import { ErrorApi, mensajeDeError } from "@/api/errores"
import type { ProductoAdmin, VarianteAdmin } from "@/api/tipos"
import { Campo } from "@/components/formulario/Campo"
import { Button } from "@/components/ui/button"
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog"
import { Input } from "@/components/ui/input"
import { soles } from "@/lib/formato"
import { aplicarErroresDelServidor } from "@/lib/validacion"
import { Tarjeta } from "@/paginas/admin/componentes"

const esquema = z.object({
  saborId: z.string(),
  presentacionId: z.string(),
  precio: z
    .string()
    .trim()
    .regex(/^\d{1,8}(\.\d{1,2})?$/, "Escribe el precio, por ejemplo 12.50")
    .refine((v) => Number(v) >= 0.1, "El precio debe ser mayor a 0"),
  stockMinimo: z
    .string()
    .trim()
    .regex(/^\d{1,6}$/, "Un número entero (0 si no quieres alerta)"),
  sku: z
    .string()
    .trim()
    .max(60, "Máximo 60 caracteres")
    .regex(/^$|^[A-Z0-9]+(-[A-Z0-9]+)*$/, "Solo mayúsculas, números y guiones, por ejemplo YG-GRIEGO-FRESA-1L"),
})
type Datos = z.infer<typeof esquema>

/** Cada combinación sabor + presentación, con su precio. El stock se cambia en Stock. */
export function VariantesProducto({ producto }: { producto: ProductoAdmin }) {
  const consultas = useQueryClient()
  const [editando, setEditando] = useState<VarianteAdmin | "nueva" | null>(null)
  const activar = useMutation({
    mutationFn: (v: VarianteAdmin) => activarVariante(v.id, !v.activo),
    onSuccess: () => void consultas.invalidateQueries({ queryKey: claveAdmin.todo }),
    onError: (error) => toast.error(mensajeDeError(error)),
  })

  return (
    <Tarjeta
      titulo="Variantes"
      acciones={
        <Button size="sm" onClick={() => setEditando("nueva")}>
          <PlusIcon aria-hidden="true" /> Agregar variante
        </Button>
      }
    >
      <p className="text-xs text-muted-foreground">
        El stock no se edita aquí: se cambia registrando un movimiento en <Link to="/admin/stock">Stock</Link>.
      </p>
      {producto.variantes.length === 0 ? (
        <p className="text-sm text-muted-foreground">
          Sin variantes: el producto no aparece en la tienda hasta que tenga al menos una.
        </p>
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full min-w-[34rem] text-sm">
            <thead className="text-left text-xs text-muted-foreground">
              <tr>
                <th className="py-2 pr-2 font-semibold">Variante</th>
                <th className="py-2 pr-2 font-semibold">SKU</th>
                <th className="py-2 pr-2 text-right font-semibold">Precio</th>
                <th className="py-2 pr-2 text-right font-semibold">Stock</th>
                <th className="py-2 pr-2 text-right font-semibold">Mín.</th>
                <th className="py-2">
                  <span className="sr-only">Acciones</span>
                </th>
              </tr>
            </thead>
            <tbody className="divide-y divide-borde">
              {producto.variantes.map((v) => (
                <tr key={v.id} className={v.activo ? "" : "text-muted-foreground"}>
                  <td className="py-2 pr-2 font-semibold">
                    {v.descripcion || "Única"}
                    {!v.activo && <span className="ml-1 text-xs font-normal">(oculta)</span>}
                  </td>
                  <td className="py-2 pr-2 text-xs">{v.sku}</td>
                  <td className="py-2 pr-2 text-right tabular-nums">{soles(v.precio)}</td>
                  <td className="py-2 pr-2 text-right tabular-nums">{v.stock}</td>
                  <td className="py-2 pr-2 text-right tabular-nums">{v.stockMinimo}</td>
                  <td className="py-2 text-right whitespace-nowrap">
                    <Button variant="ghost" size="sm" onClick={() => setEditando(v)}>
                      Editar
                    </Button>
                    <Button variant="ghost" size="sm" disabled={activar.isPending} onClick={() => activar.mutate(v)}>
                      {v.activo ? "Ocultar" : "Mostrar"}
                    </Button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {editando && (
        <DialogoVariante
          producto={producto}
          variante={editando === "nueva" ? null : editando}
          onCerrar={() => setEditando(null)}
        />
      )}
    </Tarjeta>
  )
}

function DialogoVariante({
  producto,
  variante,
  onCerrar,
}: {
  producto: ProductoAdmin
  variante: VarianteAdmin | null
  onCerrar: () => void
}) {
  const consultas = useQueryClient()
  const sabores = useQuery(consultaLista("sabores"))
  const presentaciones = useQuery(consultaLista("presentaciones"))
  const { register, handleSubmit, setError, formState } = useForm<Datos>({
    resolver: zodResolver(esquema),
    defaultValues: {
      saborId: variante?.sabor ? String(variante.sabor.id) : "",
      presentacionId: variante?.presentacion ? String(variante.presentacion.id) : "",
      precio: variante ? Number(variante.precio).toFixed(2) : "",
      stockMinimo: variante ? String(variante.stockMinimo) : "0",
      sku: variante?.sku ?? "",
    },
  })

  async function guardar(datos: Datos) {
    const cuerpo = {
      saborId: datos.saborId ? Number(datos.saborId) : undefined,
      presentacionId: datos.presentacionId ? Number(datos.presentacionId) : undefined,
      precio: Number(datos.precio),
      stockMinimo: Number(datos.stockMinimo),
      sku: datos.sku || undefined,
    }
    try {
      if (variante) await editarVariante(variante.id, cuerpo)
      else await crearVariante(producto.id, cuerpo)
      void consultas.invalidateQueries({ queryKey: claveAdmin.todo })
      toast.success(variante ? "Guardamos la variante." : "Variante agregada. Registra su stock en Stock.")
      onCerrar()
    } catch (error) {
      if (error instanceof ErrorApi && error.codigo === "VARIANTE_DUPLICADA") {
        setError("saborId", { type: "server", message: error.message })
      } else if (error instanceof ErrorApi && error.codigo === "SKU_DUPLICADO") {
        setError("sku", { type: "server", message: error.message })
      } else if (!aplicarErroresDelServidor(error, setError)) {
        toast.error(mensajeDeError(error))
      }
    }
  }

  const opciones = (lista: typeof sabores.data, actual?: number) =>
    lista
      ?.filter((x) => x.activo || x.id === actual)
      .map((x) => (
        <option key={x.id} value={x.id}>
          {x.nombre}
        </option>
      ))

  return (
    <Dialog open onOpenChange={(abierto) => !abierto && onCerrar()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{variante ? "Editar variante" : "Nueva variante"}</DialogTitle>
          <DialogDescription>
            {producto.nombre}. Sabor y presentación son opcionales; la combinación no se puede repetir.
          </DialogDescription>
        </DialogHeader>
        <form noValidate onSubmit={handleSubmit(guardar)} className="grid gap-4 sm:grid-cols-2">
          <Campo etiqueta="Sabor" error={formState.errors.saborId?.message}>
            {(props) => (
              <select
                {...props}
                {...register("saborId")}
                className="h-11 w-full rounded-md border border-input bg-white px-3"
              >
                <option value="">Sin sabor</option>
                {opciones(sabores.data, variante?.sabor?.id)}
              </select>
            )}
          </Campo>
          <Campo etiqueta="Presentación" error={formState.errors.presentacionId?.message}>
            {(props) => (
              <select
                {...props}
                {...register("presentacionId")}
                className="h-11 w-full rounded-md border border-input bg-white px-3"
              >
                <option value="">Sin presentación</option>
                {opciones(presentaciones.data, variante?.presentacion?.id)}
              </select>
            )}
          </Campo>
          <Campo etiqueta="Precio (S/)" requerido error={formState.errors.precio?.message}>
            {(props) => (
              <Input
                {...props}
                {...register("precio")}
                inputMode="decimal"
                placeholder="12.50"
                className="h-11 bg-white"
              />
            )}
          </Campo>
          <Campo
            etiqueta="Stock mínimo"
            requerido
            ayuda="Avisa cuando quede esto o menos."
            error={formState.errors.stockMinimo?.message}
          >
            {(props) => <Input {...props} {...register("stockMinimo")} inputMode="numeric" className="h-11 bg-white" />}
          </Campo>
          <div className="sm:col-span-2">
            <Campo etiqueta="SKU" ayuda="Vacío: se genera solo." error={formState.errors.sku?.message}>
              {(props) => <Input {...props} {...register("sku")} className="h-11 bg-white uppercase" />}
            </Campo>
          </div>
          <DialogFooter className="sm:col-span-2">
            <Button type="button" variant="ghost" onClick={onCerrar}>
              Cancelar
            </Button>
            <Button type="submit" disabled={formState.isSubmitting}>
              {formState.isSubmitting ? "Guardando…" : "Guardar variante"}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  )
}
