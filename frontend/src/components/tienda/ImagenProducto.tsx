import { cn } from "@/lib/utils"

/**
 * Foto de un producto (Cloudinary la entrega optimizada). Sin foto se muestra la inicial
 * sobre el verde suave de la marca, para que la tarjeta no quede vacía.
 */
export function ImagenProducto({
  url,
  nombre,
  className,
  prioridad = false,
}: {
  url: string | null | undefined
  nombre: string
  className?: string
  /** true solo para la imagen principal de la página: no se difiere su carga. */
  prioridad?: boolean
}) {
  if (url) {
    return (
      <img
        src={url}
        alt={nombre}
        loading={prioridad ? "eager" : "lazy"}
        decoding="async"
        className={cn("aspect-square w-full rounded-xl bg-verde-100 object-cover", className)}
      />
    )
  }
  return (
    <div
      role="img"
      aria-label={nombre}
      className={cn(
        "flex aspect-square w-full items-center justify-center rounded-xl bg-verde-100 font-heading text-5xl text-verde-500",
        className,
      )}
    >
      {nombre.trim().charAt(0).toUpperCase()}
    </div>
  )
}
