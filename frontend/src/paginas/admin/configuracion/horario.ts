import type { Horario, Tramo } from "@/api/tipos"

export type Dia = keyof Horario

export const DIAS: { clave: Dia; nombre: string }[] = [
  { clave: "lun", nombre: "Lunes" },
  { clave: "mar", nombre: "Martes" },
  { clave: "mie", nombre: "Miércoles" },
  { clave: "jue", nombre: "Jueves" },
  { clave: "vie", nombre: "Viernes" },
  { clave: "sab", nombre: "Sábado" },
  { clave: "dom", nombre: "Domingo" },
]

/**
 * Los mismos problemas que revisa el backend (Horario.errores): la hora de inicio antes
 * que la de fin y tramos que no se superponen. Un día sin tramos está cerrado.
 */
export function erroresHorario(horario: Horario): string[] {
  const errores: string[] = []
  for (const { clave, nombre } of DIAS) {
    const tramos = [...horario[clave]].sort((a, b) => a.desde.localeCompare(b.desde))
    for (const tramo of tramos) {
      if (!/^\d{2}:\d{2}$/.test(tramo.desde) || !/^\d{2}:\d{2}$/.test(tramo.hasta)) {
        errores.push(`${nombre}: completa las dos horas`)
      } else if (tramo.desde >= tramo.hasta) {
        errores.push(`${nombre}: la hora de inicio (${tramo.desde}) debe ser anterior a la de fin (${tramo.hasta})`)
      }
    }
    for (let i = 1; i < tramos.length; i++) {
      if (tramos[i].desde < tramos[i - 1].hasta) errores.push(`${nombre}: los tramos se superponen`)
    }
  }
  return errores
}

/** Agrega un tramo después del último (por defecto 09:00–13:00, o la tarde si ya hay mañana). */
export function agregarTramo(horario: Horario, dia: Dia): Horario {
  const tramos = horario[dia]
  const nuevo: Tramo = tramos.length === 0 ? { desde: "09:00", hasta: "13:00" } : { desde: "15:00", hasta: "20:00" }
  return { ...horario, [dia]: [...tramos, nuevo] }
}

export function quitarTramo(horario: Horario, dia: Dia, indice: number): Horario {
  return { ...horario, [dia]: horario[dia].filter((_, i) => i !== indice) }
}

export function cambiarTramo(horario: Horario, dia: Dia, indice: number, cambio: Partial<Tramo>): Horario {
  return { ...horario, [dia]: horario[dia].map((t, i) => (i === indice ? { ...t, ...cambio } : t)) }
}

/** Copia los tramos de un día a todos los demás de lunes a sábado (el caso más común). */
export function copiarALaSemana(horario: Horario, desde: Dia): Horario {
  const copia = { ...horario }
  for (const { clave } of DIAS) {
    if (clave !== "dom") copia[clave] = horario[desde].map((t) => ({ ...t }))
  }
  return copia
}
