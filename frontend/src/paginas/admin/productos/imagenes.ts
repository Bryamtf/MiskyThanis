/** Igual que el backend (app.imagenes y PropiedadesImagenes). */
export const MAX_IMAGENES = 6
export const MAX_BYTES = 5 * 1024 * 1024
export const TIPOS_IMAGEN = ["image/jpeg", "image/png", "image/webp"]

/** Por qué no se puede subir el archivo, o null si se puede. El backend lo vuelve a revisar. */
export function problemaDeImagen(archivo: File, yaHay: number): string | null {
  if (yaHay >= MAX_IMAGENES) return `Un producto puede tener hasta ${MAX_IMAGENES} fotos.`
  if (!TIPOS_IMAGEN.includes(archivo.type)) return "Sube una foto en JPG, PNG o WebP."
  if (archivo.size > MAX_BYTES) return "La foto pesa más de 5 MB."
  return null
}

/** Mueve un elemento una posición (−1 izquierda, +1 derecha). */
export function mover<T>(lista: T[], indice: number, direccion: -1 | 1): T[] {
  const destino = indice + direccion
  if (destino < 0 || destino >= lista.length) return lista
  const copia = [...lista]
  ;[copia[indice], copia[destino]] = [copia[destino], copia[indice]]
  return copia
}
