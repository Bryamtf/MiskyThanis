import { useQuery } from "@tanstack/react-query"
import { ArrowLeftIcon } from "lucide-react"
import { useState } from "react"
import { Link, useNavigate, useParams } from "react-router"
import { toast } from "sonner"

import { consultaProducto } from "@/api/catalogo"
import { ErrorApi, mensajeDeError } from "@/api/errores"
import type { ProductoDetalle, VariantePublica } from "@/api/tipos"
import { EtiquetaDisponibilidad, EtiquetaNuevo } from "@/components/tienda/EtiquetaDisponibilidad"
import { ImagenProducto } from "@/components/tienda/ImagenProducto"
import { SelectorCantidad } from "@/components/tienda/SelectorCantidad"
import { Button } from "@/components/ui/button"
import { Skeleton } from "@/components/ui/skeleton"
import { MAX_UNIDADES, useCarrito } from "@/estado/carrito"
import { soles } from "@/lib/formato"
import { cn } from "@/lib/utils"
import { NoEncontrado } from "@/paginas/NoEncontrado"
import {
  elegir,
  presentacionesPara,
  sabores,
  variantePorDefecto,
  type Opcion,
} from "@/paginas/tienda/producto/seleccion"

/** Página de un producto: fotos, descripción y elección de sabor, presentación y cantidad. */
export function Producto() {
  const { slug = "" } = useParams()
  const consulta = useQuery(consultaProducto(slug))

  if (consulta.isPending) {
    return (
      <div className="grid gap-6 sm:grid-cols-2">
        <Skeleton className="aspect-square rounded-2xl" />
        <div className="flex flex-col gap-3">
          <Skeleton className="h-9 w-3/4" />
          <Skeleton className="h-5 w-1/2" />
          <Skeleton className="h-24" />
        </div>
      </div>
    )
  }
  if (consulta.isError) {
    if (consulta.error instanceof ErrorApi && consulta.error.estado === 404) return <NoEncontrado />
    return <p className="py-10 text-center text-muted-foreground">{mensajeDeError(consulta.error)}</p>
  }
  // key: al pasar a otro producto, la selección empieza de cero.
  return <DetalleProducto key={consulta.data.id} producto={consulta.data} />
}

function DetalleProducto({ producto }: { producto: ProductoDetalle }) {
  const navegar = useNavigate()
  const agregar = useCarrito((estado) => estado.agregar)
  const [seleccion, setSeleccion] = useState<VariantePublica | undefined>(() => variantePorDefecto(producto.variantes))
  const [cantidad, setCantidad] = useState(1)
  const [foto, setFoto] = useState(0)
  const enCarrito = useCarrito((estado) => estado.items.find((i) => i.varianteId === seleccion?.id)?.cantidad ?? 0)

  const opcionesSabor = sabores(producto.variantes)
  const saborId = seleccion?.sabor?.id ?? null
  const opcionesPresentacion = presentacionesPara(producto.variantes, saborId)
  const agotada = !seleccion || seleccion.disponibilidad === "AGOTADO"
  const maximo = Math.max(MAX_UNIDADES - enCarrito, 0)
  const imagen = producto.imagenes[foto] ?? producto.imagenes[0]

  function agregarAlPedido() {
    if (!seleccion) return
    const agregado = agregar(
      {
        varianteId: seleccion.id,
        producto: producto.nombre,
        variante: seleccion.descripcion,
        precio: Number(seleccion.precio),
        slug: producto.slug,
        miniatura: producto.imagenes[0]?.miniatura ?? null,
      },
      Math.min(cantidad, maximo),
    )
    if (!agregado) {
      toast.error(`Puedes pedir hasta ${MAX_UNIDADES} unidades de cada producto.`)
      return
    }
    toast.success(`${producto.nombre} en tu pedido`, {
      action: { label: "Ver pedido", onClick: () => navegar("/carrito") },
    })
    setCantidad(1)
  }

  return (
    <div className="flex flex-col gap-4">
      <Link to="/#catalogo" className="inline-flex items-center gap-1 self-start text-sm font-semibold">
        <ArrowLeftIcon aria-hidden="true" className="size-4" /> Volver al catálogo
      </Link>

      <div className="grid gap-6 sm:grid-cols-2 sm:gap-10">
        <div className="flex flex-col gap-3">
          <ImagenProducto url={imagen?.url} nombre={producto.nombre} prioridad className="rounded-2xl" />
          {producto.imagenes.length > 1 && (
            <div className="flex gap-2 overflow-x-auto" role="group" aria-label="Fotos">
              {producto.imagenes.map((img, i) => (
                <button
                  key={img.id}
                  type="button"
                  aria-label={`Foto ${i + 1}`}
                  aria-pressed={i === foto}
                  onClick={() => setFoto(i)}
                  className={cn(
                    "size-16 shrink-0 overflow-hidden rounded-lg border-2",
                    i === foto ? "border-primary" : "border-transparent",
                  )}
                >
                  <img src={img.miniatura} alt="" className="size-full object-cover" />
                </button>
              ))}
            </div>
          )}
        </div>

        <div className="flex flex-col gap-5">
          <div className="flex flex-col gap-2">
            <div className="flex flex-wrap gap-1">
              {producto.nuevo && <EtiquetaNuevo />}
              {seleccion && <EtiquetaDisponibilidad valor={seleccion.disponibilidad} />}
            </div>
            <h1 className="text-3xl leading-tight font-semibold sm:text-4xl">{producto.nombre}</h1>
            <p className="text-sm text-muted-foreground">{producto.categoria.nombre}</p>
            <p className="text-2xl font-bold tabular-nums">{seleccion ? soles(seleccion.precio) : "—"}</p>
          </div>

          {producto.descripcion && <p className="whitespace-pre-line text-texto">{producto.descripcion}</p>}

          {opcionesSabor.length > 1 && (
            <GrupoOpciones
              titulo="Sabor"
              opciones={opcionesSabor}
              elegida={saborId}
              onElegir={(id) => setSeleccion(elegir(producto.variantes, id, seleccion?.presentacion?.id ?? null))}
            />
          )}
          {opcionesPresentacion.length > 1 && (
            <GrupoOpciones
              titulo="Presentación"
              opciones={opcionesPresentacion}
              elegida={seleccion?.presentacion?.id ?? null}
              onElegir={(id) => setSeleccion(elegir(producto.variantes, saborId, id))}
            />
          )}

          {agotada ? (
            <Button disabled className="h-12">
              Sin stock por ahora
            </Button>
          ) : (
            <div className="flex flex-wrap items-center gap-3">
              <SelectorCantidad
                valor={Math.min(cantidad, Math.max(maximo, 1))}
                onCambiar={setCantidad}
                maximo={Math.max(maximo, 1)}
                etiqueta={`${producto.nombre} ${seleccion.descripcion}`}
              />
              <Button className="h-12 flex-1 px-6" disabled={maximo === 0} onClick={agregarAlPedido}>
                {maximo === 0 ? "Máximo en tu pedido" : "Agregar al pedido"}
              </Button>
            </div>
          )}
          {enCarrito > 0 && (
            <p className="text-sm text-muted-foreground">
              Ya tienes {enCarrito} en tu pedido. <Link to="/carrito">Ver pedido</Link>
            </p>
          )}
        </div>
      </div>
    </div>
  )
}

function GrupoOpciones({
  titulo,
  opciones,
  elegida,
  onElegir,
}: {
  titulo: string
  opciones: Opcion[]
  elegida: number | null
  onElegir: (id: number) => void
}) {
  return (
    <fieldset className="flex flex-col gap-2">
      <legend className="mb-2 font-bold text-verde-900">{titulo}</legend>
      <div className="flex flex-wrap gap-2">
        {opciones.map((opcion) => (
          <button
            key={opcion.id}
            type="button"
            aria-pressed={opcion.id === elegida}
            onClick={() => onElegir(opcion.id)}
            className={cn(
              "min-h-11 rounded-full border px-4 font-semibold transition-colors",
              opcion.id === elegida
                ? "border-primary bg-primary text-primary-foreground"
                : "border-borde bg-white text-texto hover:bg-verde-100",
            )}
          >
            {opcion.nombre}
          </button>
        ))}
      </div>
    </fieldset>
  )
}
