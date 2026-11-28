import { useEffect, useState } from "react"

/** El valor, pero solo después de que deje de cambiar por `ms` (para no buscar con cada letra). */
export function useRetrasado<T>(valor: T, ms = 300): T {
  const [retrasado, setRetrasado] = useState(valor)
  useEffect(() => {
    const temporizador = setTimeout(() => setRetrasado(valor), ms)
    return () => clearTimeout(temporizador)
  }, [valor, ms])
  return retrasado
}
