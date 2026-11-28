import { useQuery } from "@tanstack/react-query"
import { LeafIcon, MessageCircleIcon, SparklesIcon } from "lucide-react"

import { consultaEstadoTienda } from "@/api/tienda"
import { Button } from "@/components/ui/button"
import { soles } from "@/lib/formato"
import { Catalogo } from "@/paginas/tienda/catalogo/Catalogo"
import { enlaceWhatsapp } from "@/lib/whatsapp"

/** Portada con el catálogo (como en el prototipo: todo en una página). */
export function Inicio() {
  const { data: estado } = useQuery(consultaEstadoTienda)
  const whatsapp = estado?.whatsappTienda ? enlaceWhatsapp(estado.whatsappTienda, "Hola, Misky Thani's.") : null

  return (
    <div className="flex flex-col gap-14">
      <section className="flex flex-col gap-5 pt-4 text-center sm:pt-10">
        <p className="text-sm font-bold tracking-wide text-verde-700 uppercase">Yogurt artesanal · Chiclayo</p>
        <h1 className="text-4xl leading-tight font-semibold sm:text-5xl">
          Yogurt artesanal con ingredientes naturales
        </h1>
        <p className="font-script text-3xl text-durazno">Unidos en familia, unidos en cada cucharada</p>
        <p className="mx-auto max-w-xl text-lg text-muted-foreground">
          Probióticos vivos y fermentación natural. Personaliza tu yogurt con tus frutas favoritas, arma tu pedido y lo
          coordinamos contigo por WhatsApp.
        </p>
        <div className="flex flex-wrap justify-center gap-3">
          <Button asChild size="lg" className="h-12 px-6">
            <a href="#catalogo">Ver catálogo</a>
          </Button>
          {whatsapp && (
            <Button asChild size="lg" variant="secondary" className="h-12 px-6">
              <a href={whatsapp} target="_blank" rel="noopener">
                <MessageCircleIcon aria-hidden="true" />
                Escríbenos por WhatsApp
              </a>
            </Button>
          )}
        </div>
        {estado && Number(estado.pedidoMinimo) > 0 && (
          <p className="text-sm text-muted-foreground">Pedido mínimo: {soles(estado.pedidoMinimo)}</p>
        )}
        <ul className="mx-auto flex flex-wrap justify-center gap-x-6 gap-y-2 text-sm font-semibold text-verde-900">
          <li className="flex items-center gap-1.5">
            <LeafIcon aria-hidden="true" className="size-4 text-verde-500" /> Ingredientes naturales
          </li>
          <li className="flex items-center gap-1.5">
            <SparklesIcon aria-hidden="true" className="size-4 text-verde-500" /> Fermentación natural
          </li>
          <li className="flex items-center gap-1.5">
            <SparklesIcon aria-hidden="true" className="size-4 text-verde-500" /> Probióticos vivos
          </li>
        </ul>
      </section>

      <section aria-labelledby="titulo-pasos" className="rounded-3xl bg-verde-100 px-5 py-8">
        <h2 id="titulo-pasos" className="text-center text-2xl font-semibold">
          Así de fácil
        </h2>
        <ol className="mt-6 grid gap-5 sm:grid-cols-3">
          <Paso numero={1} titulo="Elige tus productos" texto="Sabor, presentación y cantidad." />
          <Paso numero={2} titulo="Envíalo por WhatsApp" texto="Tu pedido llega escrito y con número." />
          <Paso
            numero={3}
            titulo="Recíbelo en casa"
            texto="Coordinamos entrega y pago contigo en Chiclayo, José Leonardo Ortiz o La Victoria."
          />
        </ol>
      </section>

      <Catalogo />
    </div>
  )
}

function Paso({ numero, titulo, texto }: { numero: number; titulo: string; texto: string }) {
  return (
    <li className="flex gap-3">
      <span className="flex size-9 shrink-0 items-center justify-center rounded-full bg-primary font-bold text-primary-foreground">
        {numero}
      </span>
      <div>
        <p className="font-bold text-verde-900">{titulo}</p>
        <p className="text-sm text-muted-foreground">{texto}</p>
      </div>
    </li>
  )
}
