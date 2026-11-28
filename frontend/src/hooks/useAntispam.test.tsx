import { act, render, renderHook, waitFor } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"

import { ENCABEZADO_TOKEN, ENCABEZADO_TRAMPA } from "@/api/antispam"
import { CampoTrampa } from "@/components/CampoTrampa"
import { useAntispam } from "@/hooks/useAntispam"

function simularToken(valor = "123.firma") {
  const fetchFalso = vi.fn(async () =>
    Response.json({ token: valor, expiraEn: new Date(Date.now() + 2 * 3_600_000).toISOString() }),
  )
  vi.stubGlobal("fetch", fetchFalso)
  return fetchFalso
}

describe("useAntispam", () => {
  it("pide el token al abrir el formulario y lo manda al enviar", async () => {
    const fetchFalso = simularToken()
    const { result } = renderHook(() => useAntispam())

    await waitFor(() => expect(fetchFalso).toHaveBeenCalledTimes(1))
    let encabezados: Record<string, string> = {}
    await act(async () => {
      encabezados = await result.current.encabezados()
    })

    expect(encabezados).toEqual({ [ENCABEZADO_TOKEN]: "123.firma" })
    expect(fetchFalso).toHaveBeenCalledTimes(1) // reutiliza el token vigente
  })

  it("en el login no pide token: solo el campo trampa", async () => {
    const fetchFalso = simularToken()
    const { result } = renderHook(() => useAntispam(false))

    const encabezados = await result.current.encabezados()

    expect(encabezados).toEqual({})
    expect(fetchFalso).not.toHaveBeenCalled()
  })

  it("si un bot llena el campo trampa, se manda en X-Sitio-Web", async () => {
    simularToken()
    const { result } = renderHook(() => useAntispam(false))
    const { container } = render(<CampoTrampa {...result.current.campoTrampa} />)

    const campo = container.querySelector<HTMLInputElement>("#sitio_web")!
    campo.value = "https://spam.example"

    expect(await result.current.encabezados()).toEqual({ [ENCABEZADO_TRAMPA]: "https://spam.example" })
  })

  it("el campo trampa no se puede alcanzar con el teclado ni lo lee un lector de pantalla", () => {
    const { container } = render(<CampoTrampa ref={{ current: null }} />)

    expect(container.querySelector("#sitio_web")).toHaveAttribute("tabindex", "-1")
    expect(container.firstElementChild).toHaveAttribute("aria-hidden", "true")
  })
})
