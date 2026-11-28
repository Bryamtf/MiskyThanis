import { useMutation, useQueryClient } from "@tanstack/react-query"
import { ArrowLeftIcon, ArrowRightIcon, Trash2Icon, UploadIcon } from "lucide-react"
import { useRef } from "react"
import { toast } from "sonner"

import { borrarImagen, claveAdmin, ordenarImagenes, subirImagen } from "@/api/admin"
import { mensajeDeError } from "@/api/errores"
import type { ProductoAdmin } from "@/api/tipos"
import { Button } from "@/components/ui/button"
import { Tarjeta } from "@/paginas/admin/componentes"
import { MAX_IMAGENES, mover, problemaDeImagen, TIPOS_IMAGEN } from "@/paginas/admin/productos/imagenes"

/** Fotos en Cloudinary (subidas a través del backend). La primera es la principal. */
export function ImagenesProducto({ producto }: { producto: ProductoAdmin }) {
  const consultas = useQueryClient()
  const entrada = useRef<HTMLInputElement>(null)
  const refrescar = () => {
    void consultas.invalidateQueries({ queryKey: claveAdmin.producto(producto.id) })
    void consultas.invalidateQueries({ queryKey: claveAdmin.productos })
  }

  const subir = useMutation({
    mutationFn: async (archivos: File[]) => {
      let hay = producto.imagenes.length
      for (const archivo of archivos) {
        const problema = problemaDeImagen(archivo, hay)
        if (problema) throw new Error(`${archivo.name}: ${problema}`)
        await subirImagen(producto.id, archivo)
        hay++
      }
    },
    onSuccess: () => toast.success("Fotos subidas."),
    onError: (error) =>
      toast.error(error instanceof Error && !("codigo" in error) ? error.message : mensajeDeError(error)),
    onSettled: refrescar,
  })
  const ordenar = useMutation({
    mutationFn: (ids: number[]) => ordenarImagenes(producto.id, ids),
    onError: (error) => toast.error(mensajeDeError(error)),
    onSettled: refrescar,
  })
  const borrar = useMutation({
    mutationFn: (imagenId: number) => borrarImagen(producto.id, imagenId),
    onSuccess: () => toast.success("Foto borrada."),
    onError: (error) => toast.error(mensajeDeError(error)),
    onSettled: refrescar,
  })

  const imagenes = producto.imagenes
  const ocupado = subir.isPending || ordenar.isPending || borrar.isPending
  return (
    <Tarjeta
      titulo={`Fotos (${imagenes.length} de ${MAX_IMAGENES})`}
      acciones={
        <>
          <input
            ref={entrada}
            type="file"
            accept={TIPOS_IMAGEN.join(",")}
            multiple
            className="sr-only"
            aria-label="Elegir fotos"
            onChange={(e) => {
              const archivos = Array.from(e.target.files ?? [])
              e.target.value = ""
              if (archivos.length) subir.mutate(archivos)
            }}
          />
          <Button
            size="sm"
            disabled={ocupado || imagenes.length >= MAX_IMAGENES}
            onClick={() => entrada.current?.click()}
          >
            <UploadIcon aria-hidden="true" /> {subir.isPending ? "Subiendo…" : "Subir fotos"}
          </Button>
        </>
      }
    >
      <p className="text-xs text-muted-foreground">
        JPG, PNG o WebP de hasta 5 MB. La primera es la que se ve en el catálogo.
      </p>
      {imagenes.length === 0 ? (
        <p className="text-sm text-muted-foreground">Sin fotos: la tienda muestra la inicial del producto.</p>
      ) : (
        <ol className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-6">
          {imagenes.map((img, i) => (
            <li key={img.id} className="flex flex-col gap-1">
              <img
                src={img.miniatura}
                alt={`Foto ${i + 1} de ${producto.nombre}`}
                className="aspect-square w-full rounded-lg object-cover"
              />
              <div className="flex justify-between">
                <Button
                  variant="ghost"
                  size="icon"
                  aria-label={`Mover la foto ${i + 1} a la izquierda`}
                  disabled={ocupado || i === 0}
                  onClick={() => ordenar.mutate(mover(imagenes, i, -1).map((x) => x.id))}
                >
                  <ArrowLeftIcon aria-hidden="true" />
                </Button>
                <Button
                  variant="ghost"
                  size="icon"
                  aria-label={`Borrar la foto ${i + 1}`}
                  disabled={ocupado}
                  onClick={() => window.confirm("¿Borrar esta foto?") && borrar.mutate(img.id)}
                >
                  <Trash2Icon aria-hidden="true" className="text-fresa" />
                </Button>
                <Button
                  variant="ghost"
                  size="icon"
                  aria-label={`Mover la foto ${i + 1} a la derecha`}
                  disabled={ocupado || i === imagenes.length - 1}
                  onClick={() => ordenar.mutate(mover(imagenes, i, 1).map((x) => x.id))}
                >
                  <ArrowRightIcon aria-hidden="true" />
                </Button>
              </div>
            </li>
          ))}
        </ol>
      )}
    </Tarjeta>
  )
}
