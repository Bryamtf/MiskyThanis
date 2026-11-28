import { zodResolver } from "@hookform/resolvers/zod"
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { ArrowLeftIcon } from "lucide-react"
import { useForm, useWatch } from "react-hook-form"
import { Link, useNavigate, useParams } from "react-router"
import { toast } from "sonner"
import { z } from "zod"

import {
  activarProducto,
  claveAdmin,
  consultaLista,
  consultaProductoAdmin,
  crearProducto,
  editarProducto,
} from "@/api/admin"
import { ErrorApi, mensajeDeError } from "@/api/errores"
import type { ProductoAdmin } from "@/api/tipos"
import { Campo } from "@/components/formulario/Campo"
import { Button } from "@/components/ui/button"
import { Checkbox } from "@/components/ui/checkbox"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { Skeleton } from "@/components/ui/skeleton"
import { Textarea } from "@/components/ui/textarea"
import { aplicarErroresDelServidor } from "@/lib/validacion"
import { Tarjeta, Vacio } from "@/paginas/admin/componentes"
import { ImagenesProducto } from "@/paginas/admin/productos/ImagenesProducto"
import { VariantesProducto } from "@/paginas/admin/productos/VariantesProducto"

const esquema = z.object({
  nombre: z.string().trim().min(1, "Escribe el nombre").max(120, "Máximo 120 caracteres"),
  categoriaId: z.string().min(1, "Elige una categoría"),
  slug: z
    .string()
    .trim()
    .max(140, "Máximo 140 caracteres")
    .regex(/^$|^[a-z0-9]+(-[a-z0-9]+)*$/, "Solo minúsculas, números y guiones, por ejemplo yogurt-griego"),
  descripcion: z.string().trim().max(2000, "Máximo 2000 caracteres"),
  destacado: z.boolean(),
})
type Datos = z.infer<typeof esquema>

/** /admin/productos/nuevo y /admin/productos/:id. Imágenes y variantes, una vez creado. */
export function EditorProducto() {
  const { id } = useParams()
  const nuevo = id === "nuevo"
  const producto = useQuery({ ...consultaProductoAdmin(Number(id)), enabled: !nuevo })

  return (
    <div className="flex flex-col gap-4">
      <Link to="/admin/productos" className="inline-flex items-center gap-1 self-start text-sm font-semibold">
        <ArrowLeftIcon aria-hidden="true" className="size-4" /> Productos
      </Link>
      {nuevo ? (
        <>
          <h1 className="text-2xl font-semibold sm:text-3xl">Nuevo producto</h1>
          <DatosProducto />
          <Vacio>Después de guardarlo podrás subir sus fotos y agregar sus variantes con precio.</Vacio>
        </>
      ) : producto.isPending ? (
        <Skeleton className="h-96 rounded-2xl" />
      ) : producto.isError ? (
        <Vacio>{mensajeDeError(producto.error)}</Vacio>
      ) : (
        <>
          <h1 className="text-2xl font-semibold sm:text-3xl">{producto.data.nombre}</h1>
          <DatosProducto producto={producto.data} />
          <ImagenesProducto producto={producto.data} />
          <VariantesProducto producto={producto.data} />
        </>
      )}
    </div>
  )
}

function DatosProducto({ producto }: { producto?: ProductoAdmin }) {
  const consultas = useQueryClient()
  const navegar = useNavigate()
  const categorias = useQuery(consultaLista("categorias"))
  const { register, handleSubmit, setError, setValue, control, formState } = useForm<Datos>({
    resolver: zodResolver(esquema),
    values: {
      nombre: producto?.nombre ?? "",
      categoriaId: producto ? String(producto.categoria.id) : "",
      slug: producto?.slug ?? "",
      descripcion: producto?.descripcion ?? "",
      destacado: producto?.destacado ?? false,
    },
  })

  const [categoriaElegida, destacado] = useWatch({ control, name: ["categoriaId", "destacado"] })

  async function guardar(datos: Datos) {
    const cuerpo = {
      nombre: datos.nombre,
      categoriaId: Number(datos.categoriaId),
      slug: datos.slug || undefined,
      descripcion: datos.descripcion || undefined,
      destacado: datos.destacado,
    }
    try {
      const guardado = producto ? await editarProducto(producto.id, cuerpo) : await crearProducto(cuerpo)
      consultas.setQueryData(claveAdmin.producto(guardado.id), guardado)
      void consultas.invalidateQueries({ queryKey: claveAdmin.productos })
      toast.success(producto ? "Guardamos el producto." : "Producto creado. Ahora sube sus fotos y variantes.")
      if (!producto) navegar(`/admin/productos/${guardado.id}`, { replace: true })
    } catch (error) {
      if (error instanceof ErrorApi && error.codigo === "SLUG_DUPLICADO") {
        setError("slug", { type: "server", message: error.message })
      } else if (!aplicarErroresDelServidor(error, setError)) {
        toast.error(mensajeDeError(error))
      }
    }
  }

  const visible = useMutation({
    mutationFn: (activo: boolean) => activarProducto(producto!.id, activo),
    onSuccess: (guardado) => {
      consultas.setQueryData(claveAdmin.producto(guardado.id), guardado)
      void consultas.invalidateQueries({ queryKey: claveAdmin.productos })
      toast.success(guardado.activo ? "El producto se ve en la tienda." : "Ocultamos el producto de la tienda.")
    },
    onError: (error) => toast.error(mensajeDeError(error)),
  })

  return (
    <Tarjeta
      titulo="Datos"
      acciones={
        producto && (
          <Button
            variant={producto.activo ? "ghost" : "secondary"}
            size="sm"
            disabled={visible.isPending}
            onClick={() => visible.mutate(!producto.activo)}
          >
            {producto.activo ? "Ocultar de la tienda" : "Mostrar en la tienda"}
          </Button>
        )
      }
    >
      {producto && !producto.activo && (
        <p className="rounded-lg bg-muted p-2 text-sm">Oculto: no aparece en la tienda.</p>
      )}
      <form noValidate onSubmit={handleSubmit(guardar)} className="grid gap-4 sm:grid-cols-2">
        <Campo etiqueta="Nombre" requerido error={formState.errors.nombre?.message}>
          {(props) => <Input {...props} {...register("nombre")} className="h-11 bg-white" />}
        </Campo>
        <Campo etiqueta="Categoría" requerido error={formState.errors.categoriaId?.message}>
          {(props) => (
            <select
              {...props}
              {...register("categoriaId")}
              className="h-11 w-full rounded-md border border-input bg-white px-3"
            >
              <option value="">Elige una categoría</option>
              {categorias.data
                ?.filter((c) => c.activo || String(c.id) === categoriaElegida)
                .map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nombre}
                  </option>
                ))}
            </select>
          )}
        </Campo>
        <div className="sm:col-span-2">
          <Campo etiqueta="Descripción" error={formState.errors.descripcion?.message}>
            {(props) => <Textarea {...props} {...register("descripcion")} rows={3} className="bg-white" />}
          </Campo>
        </div>
        <Campo
          etiqueta="Enlace (slug)"
          ayuda={producto ? `tienda…/producto/${producto.slug}` : "Vacío: se arma del nombre."}
          error={formState.errors.slug?.message}
        >
          {(props) => <Input {...props} {...register("slug")} className="h-11 bg-white" />}
        </Campo>
        <div className="flex items-center gap-2 self-end pb-2">
          <Checkbox
            id="destacado"
            checked={destacado}
            onCheckedChange={(v) => setValue("destacado", v === true, { shouldDirty: true })}
          />
          <Label htmlFor="destacado">Destacado (sale primero en el catálogo)</Label>
        </div>
        <div className="sm:col-span-2">
          <Button type="submit" disabled={formState.isSubmitting || (producto && !formState.isDirty)}>
            {formState.isSubmitting ? "Guardando…" : producto ? "Guardar cambios" : "Crear producto"}
          </Button>
        </div>
      </form>
    </Tarjeta>
  )
}
