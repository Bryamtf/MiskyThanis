import { useCallback, useEffect, useRef } from "react"

import { encabezadosAntispam, pedirTokenFormulario } from "@/api/antispam"

/** Se pide un token nuevo un poco antes de que venza el actual (vigencia: 2 horas). */
const MARGEN_VENCIMIENTO_MS = 5 * 60_000

interface Token {
  valor: string
  expira: number
}

/**
 * Anti-spam para un formulario: pide el token al montarse y entrega lo necesario para
 * el campo trampa y los encabezados del envío.
 *
 * ```tsx
 * const antispam = useAntispam()
 * <form>… <CampoTrampa {...antispam.campoTrampa} /> …</form>
 * await api.post("/pedidos", datos, { encabezados: await antispam.encabezados() })
 * ```
 *
 * @param conToken false para el login (solo campo trampa: el gestor de contraseñas lo
 *                 envía al instante y el tiempo mínimo lo bloquearía)
 */
export function useAntispam(conToken = true) {
  const trampa = useRef<HTMLInputElement>(null)
  /** El token vigente, o el pedido en curso: si alguien envía antes de que llegue, se espera ese. */
  const token = useRef<Promise<Token> | null>(null)

  const pedirNuevo = useCallback(() => {
    const pedido = pedirTokenFormulario().then((t) => ({ valor: t.token, expira: new Date(t.expiraEn).getTime() }))
    token.current = pedido
    pedido.catch(() => {
      if (token.current === pedido) token.current = null // al enviar se vuelve a intentar
    })
    return pedido
  }, [])

  useEffect(() => {
    if (conToken) pedirNuevo().catch(() => undefined)
  }, [conToken, pedirNuevo])

  /** Encabezados para el envío; pide otro token si el actual venció o no llegó. */
  const encabezados = useCallback(async (): Promise<Record<string, string>> => {
    let valor: string | null = null
    if (conToken) {
      let vigente = await (token.current ?? pedirNuevo()).catch(() => null)
      if (!vigente || vigente.expira - Date.now() < MARGEN_VENCIMIENTO_MS) {
        vigente = await pedirNuevo()
      }
      valor = vigente.valor
    }
    return encabezadosAntispam(valor, trampa.current?.value ?? "")
  }, [conToken, pedirNuevo])

  return { campoTrampa: { ref: trampa }, encabezados }
}
