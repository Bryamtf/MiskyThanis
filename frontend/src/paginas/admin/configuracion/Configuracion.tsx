import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { PlusIcon, Trash2Icon } from "lucide-react"
import { useState } from "react"
import { toast } from "sonner"

import { claveAdmin, consultaAjustes, guardarAjustes } from "@/api/admin"
import { claves } from "@/app/consultas"
import { ErrorApi, mensajeDeError } from "@/api/errores"
import type { AjustesTienda } from "@/api/tipos"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { Skeleton } from "@/components/ui/skeleton"
import { celularVisible, normalizarCelular } from "@/lib/formato"
import { SeccionPassword } from "@/paginas/cuenta/mi-cuenta/SeccionPassword"
import { Encabezado, Tarjeta, Vacio } from "@/paginas/admin/componentes"
import { InterruptorTienda } from "@/paginas/admin/InterruptorTienda"
import { ListasCatalogo } from "@/paginas/admin/configuracion/ListasCatalogo"
import {
  agregarTramo,
  cambiarTramo,
  copiarALaSemana,
  DIAS,
  erroresHorario,
  quitarTramo,
} from "@/paginas/admin/configuracion/horario"

export function Configuracion() {
  const ajustes = useQuery(consultaAjustes)
  return (
    <div className="flex flex-col gap-5">
      <Encabezado titulo="Configuración" subtitulo="Ajustes de la tienda y de tu cuenta." />
      <Tarjeta titulo="Tienda abierta o cerrada">
        <InterruptorTienda />
        <p className="text-xs text-muted-foreground">
          "Según horario" abre y cierra sola. "Abierta" y "Cerrada" mandan sobre el horario hasta que vuelvas a "Según
          horario". Con la tienda cerrada se puede ver el catálogo pero no pedir.
        </p>
      </Tarjeta>
      {ajustes.isPending ? (
        <Skeleton className="h-96 rounded-2xl" />
      ) : ajustes.isError ? (
        <Vacio>{mensajeDeError(ajustes.error)}</Vacio>
      ) : (
        // key: al guardar, el formulario arranca de lo guardado.
        <AjustesFormulario key={JSON.stringify(ajustes.data)} inicial={ajustes.data} />
      )}
      <ListasCatalogo />
      <SeccionPassword />
    </div>
  )
}

function AjustesFormulario({ inicial }: { inicial: AjustesTienda }) {
  const consultas = useQueryClient()
  const [whatsapp, setWhatsapp] = useState(inicial.whatsappTienda ? celularVisible(inicial.whatsappTienda) : "")
  const [minimo, setMinimo] = useState(Number(inicial.pedidoMinimo).toFixed(2))
  const [horas, setHoras] = useState(String(inicial.horasExpiracionPendiente))
  const [horario, setHorario] = useState(inicial.horario)

  const celular = normalizarCelular(whatsapp)
  const errores = {
    whatsapp: celular ? null : "Escribe el celular de 9 dígitos que recibe los pedidos",
    minimo: /^\d{1,6}(\.\d{1,2})?$/.test(minimo.trim()) ? null : "Un monto en soles, por ejemplo 15 o 12.50",
    horas: /^\d+$/.test(horas) && Number(horas) >= 1 && Number(horas) <= 168 ? null : "Entre 1 y 168 horas",
  }
  const problemasHorario = erroresHorario(horario)
  const valido = !errores.whatsapp && !errores.minimo && !errores.horas && problemasHorario.length === 0

  const guardar = useMutation({
    mutationFn: () =>
      guardarAjustes({
        // El modo lo cambia el interruptor; aquí se respeta el que esté guardado.
        modoTienda: consultas.getQueryData<AjustesTienda>(consultaAjustes.queryKey)?.modoTienda ?? inicial.modoTienda,
        whatsappTienda: celular!,
        pedidoMinimo: Number(minimo),
        horasExpiracionPendiente: Number(horas),
        horario,
      }),
    onSuccess: (guardados) => {
      consultas.setQueryData(consultaAjustes.queryKey, guardados)
      void consultas.invalidateQueries({ queryKey: claves.estadoTienda })
      void consultas.invalidateQueries({ queryKey: claveAdmin.dashboard })
      toast.success("Guardamos los ajustes de la tienda.")
    },
    onError: (error) => {
      const extra = error instanceof ErrorApi ? Object.values(error.errores).join(". ") : ""
      toast.error(extra || mensajeDeError(error))
    },
  })

  return (
    <Tarjeta titulo="Ajustes de la tienda">
      <form
        noValidate
        className="flex flex-col gap-5"
        onSubmit={(e) => {
          e.preventDefault()
          if (valido) guardar.mutate()
        }}
      >
        <div className="grid gap-4 sm:grid-cols-3">
          <CampoSimple
            id="whatsapp"
            etiqueta="WhatsApp de la tienda"
            error={errores.whatsapp}
            ayuda="Aquí llegan los pedidos."
          >
            <div className="flex">
              <span className="flex items-center rounded-l-md border border-r-0 border-input bg-muted px-3 text-sm">
                +51
              </span>
              <Input
                id="whatsapp"
                inputMode="tel"
                value={whatsapp}
                onChange={(e) => setWhatsapp(e.target.value)}
                aria-invalid={Boolean(errores.whatsapp)}
                className="h-10 rounded-l-none bg-white"
              />
            </div>
          </CampoSimple>
          <CampoSimple id="minimo" etiqueta="Pedido mínimo (S/)" error={errores.minimo} ayuda="0 = sin mínimo.">
            <Input
              id="minimo"
              inputMode="decimal"
              value={minimo}
              onChange={(e) => setMinimo(e.target.value)}
              className="h-10 bg-white"
            />
          </CampoSimple>
          <CampoSimple
            id="horas"
            etiqueta="Cancelar pendientes tras (horas)"
            error={errores.horas}
            ayuda="Si nadie los confirma."
          >
            <Input
              id="horas"
              inputMode="numeric"
              value={horas}
              onChange={(e) => setHoras(e.target.value)}
              className="h-10 bg-white"
            />
          </CampoSimple>
        </div>

        <fieldset className="flex flex-col gap-3">
          <legend className="mb-2 font-semibold">Horario de atención (hora de Lima)</legend>
          {DIAS.map(({ clave, nombre }) => (
            <div key={clave} className="flex flex-wrap items-center gap-2 border-b border-borde pb-3 last:border-0">
              <span className="w-24 shrink-0 font-semibold">{nombre}</span>
              {horario[clave].length === 0 && <span className="text-sm text-muted-foreground">Cerrado</span>}
              {horario[clave].map((tramo, i) => (
                <span key={i} className="flex items-center gap-1 rounded-lg bg-muted/60 p-1">
                  <Input
                    type="time"
                    aria-label={`${nombre}, tramo ${i + 1}, desde`}
                    value={tramo.desde}
                    onChange={(e) => setHorario((h) => cambiarTramo(h, clave, i, { desde: e.target.value }))}
                    className="h-9 w-28 bg-white"
                  />
                  <span aria-hidden="true">–</span>
                  <Input
                    type="time"
                    aria-label={`${nombre}, tramo ${i + 1}, hasta`}
                    value={tramo.hasta}
                    onChange={(e) => setHorario((h) => cambiarTramo(h, clave, i, { hasta: e.target.value }))}
                    className="h-9 w-28 bg-white"
                  />
                  <Button
                    type="button"
                    variant="ghost"
                    size="icon"
                    aria-label={`Quitar el tramo ${i + 1} del ${nombre.toLowerCase()}`}
                    onClick={() => setHorario((h) => quitarTramo(h, clave, i))}
                  >
                    <Trash2Icon aria-hidden="true" className="size-4" />
                  </Button>
                </span>
              ))}
              <Button type="button" variant="ghost" size="sm" onClick={() => setHorario((h) => agregarTramo(h, clave))}>
                <PlusIcon aria-hidden="true" /> Tramo
              </Button>
              {clave === "lun" && horario.lun.length > 0 && (
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  onClick={() => setHorario((h) => copiarALaSemana(h, "lun"))}
                >
                  Copiar a lunes–sábado
                </Button>
              )}
            </div>
          ))}
          {problemasHorario.length > 0 && (
            <ul role="alert" className="list-disc pl-5 text-sm font-semibold text-fresa">
              {problemasHorario.map((p) => (
                <li key={p}>{p}</li>
              ))}
            </ul>
          )}
        </fieldset>

        <Button type="submit" className="self-start" disabled={!valido || guardar.isPending}>
          {guardar.isPending ? "Guardando…" : "Guardar ajustes"}
        </Button>
      </form>
    </Tarjeta>
  )
}

function CampoSimple({
  id,
  etiqueta,
  ayuda,
  error,
  children,
}: {
  id: string
  etiqueta: string
  ayuda?: string
  error: string | null
  children: React.ReactNode
}) {
  return (
    <div className="flex flex-col gap-1.5">
      <Label htmlFor={id} className="font-semibold">
        {etiqueta}
      </Label>
      {children}
      {error ? (
        <p role="alert" className="text-xs font-semibold text-fresa">
          {error}
        </p>
      ) : (
        ayuda && <p className="text-xs text-muted-foreground">{ayuda}</p>
      )}
    </div>
  )
}
