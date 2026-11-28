import type { VariantePublica } from "@/api/tipos"

/**
 * Elegir sabor y presentación entre las variantes de un producto. Una variante es una
 * combinación sabor + presentación (cualquiera de los dos puede faltar).
 */

export interface Opcion {
  id: number
  nombre: string
}

/** Sabores distintos, en el orden de las variantes (el backend ya las ordena). */
export function sabores(variantes: VariantePublica[]): Opcion[] {
  return unicas(variantes.map((v) => v.sabor).filter((s) => s !== null))
}

/** Presentaciones que existen para un sabor (o todas si el producto no tiene sabores). */
export function presentacionesPara(variantes: VariantePublica[], saborId: number | null): Opcion[] {
  return unicas(
    variantes
      .filter((v) => saborId === null || v.sabor?.id === saborId)
      .map((v) => v.presentacion)
      .filter((p) => p !== null),
  )
}

/** La primera que se puede comprar; si todas están agotadas, la primera. */
export function variantePorDefecto(variantes: VariantePublica[]): VariantePublica | undefined {
  return variantes.find((v) => v.disponibilidad !== "AGOTADO") ?? variantes[0]
}

/**
 * La variante para un sabor y una presentación. Si la combinación no existe (se cambió
 * el sabor y esa presentación no viene en ese sabor), se queda con el sabor elegido y
 * toma su primera presentación disponible.
 */
export function elegir(
  variantes: VariantePublica[],
  saborId: number | null,
  presentacionId: number | null,
): VariantePublica | undefined {
  const exacta = variantes.find(
    (v) => (v.sabor?.id ?? null) === saborId && (v.presentacion?.id ?? null) === presentacionId,
  )
  if (exacta) return exacta
  return variantePorDefecto(variantes.filter((v) => (v.sabor?.id ?? null) === saborId)) ?? variantePorDefecto(variantes)
}

function unicas(opciones: Opcion[]): Opcion[] {
  const vistas = new Set<number>()
  return opciones.filter((o) => (vistas.has(o.id) ? false : (vistas.add(o.id), true)))
}
