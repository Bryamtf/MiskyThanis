import type { Ref } from "react"

/**
 * Campo trampa del anti-spam: está en el formulario pero una persona no lo ve ni llega a
 * él con el teclado. Los bots llenan todos los campos; si este llega con algo, el backend
 * rechaza el envío. No usa `display:none` porque algunos bots se saltan esos campos.
 */
export function CampoTrampa({ ref }: { ref: Ref<HTMLInputElement> }) {
  return (
    <div aria-hidden="true" style={{ position: "absolute", left: "-10000px", width: 1, height: 1, overflow: "hidden" }}>
      <label htmlFor="sitio_web">Sitio web</label>
      <input ref={ref} id="sitio_web" name="sitio_web" type="text" tabIndex={-1} autoComplete="off" defaultValue="" />
    </div>
  )
}
