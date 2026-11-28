/** https://wa.me/51987654321?text=… (el número sin el +). */
export function enlaceWhatsapp(celular: string, texto?: string): string {
  const base = `https://wa.me/${celular.replace(/\D/g, "")}`
  return texto ? `${base}?text=${encodeURIComponent(texto)}` : base
}

/** El texto que lleva un enlace wa.me, para mostrarlo antes de abrir WhatsApp. */
export function textoDeWhatsapp(enlace: string | null | undefined): string | null {
  if (!enlace) return null
  try {
    return new URL(enlace).searchParams.get("text")
  } catch {
    return null
  }
}

/**
 * Abre WhatsApp. Con `location.href` y no `window.open`: iOS Safari bloquea las ventanas
 * que se abren después de esperar una respuesta del servidor (docs, sección 4).
 */
export function abrirWhatsapp(enlace: string): void {
  window.location.href = enlace
}
