/**
 * A dónde volver después de iniciar sesión (`?volver=/checkout`). Solo rutas de esta
 * misma tienda: un enlace como `?volver=https://sitio-falso.com` o `//sitio-falso.com`
 * no debe sacar al cliente de la tienda justo después de escribir su contraseña.
 */
export function destinoSeguro(valor: string | null | undefined, porDefecto = "/cuenta"): string {
  if (!valor || !valor.startsWith("/") || valor.startsWith("//") || valor.startsWith("/\\")) return porDefecto
  return valor
}

/** `/ingresar?volver=…` hacia la ruta indicada. */
export function enlaceIngresar(volver?: string): string {
  return volver ? `/ingresar?volver=${encodeURIComponent(volver)}` : "/ingresar"
}
