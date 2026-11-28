import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { useState } from "react"
import { toast } from "sonner"

import {
  activarEnLista,
  claveAdmin,
  consultaLista,
  crearEnLista,
  renombrarEnLista,
  type ElementoLista,
  type TipoLista,
} from "@/api/admin"
import { claves } from "@/app/consultas"
import { mensajeDeError } from "@/api/errores"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { cn } from "@/lib/utils"
import { Pildoras, Tarjeta } from "@/paginas/admin/componentes"

const LISTAS: { valor: TipoLista; texto: string; ayuda: string }[] = [
  { valor: "categorias", texto: "Categorías", ayuda: "Agrupan los productos en la tienda (Yogurt, Bowls, Packs…)." },
  { valor: "sabores", texto: "Sabores", ayuda: "Fresa, mango, natural…" },
  { valor: "presentaciones", texto: "Presentaciones", ayuda: "250 ml, 1 L, vaso 350 ml…" },
  {
    valor: "distritos",
    texto: "Distritos",
    ayuda: "Donde se entrega. Un distrito inactivo no aparece en el checkout.",
  },
]

/** Listas maestras. Nada se borra: se desactiva (los pedidos viejos siguen mostrándolo). */
export function ListasCatalogo() {
  const [tipo, setTipo] = useState<TipoLista>("categorias")
  const elegida = LISTAS.find((l) => l.valor === tipo)!
  return (
    <Tarjeta titulo="Listas del catálogo">
      <Pildoras etiqueta="Lista" opciones={LISTAS} valor={tipo} onCambiar={setTipo} />
      <p className="text-xs text-muted-foreground">{elegida.ayuda}</p>
      <Lista key={tipo} tipo={tipo} />
    </Tarjeta>
  )
}

function Lista({ tipo }: { tipo: TipoLista }) {
  const consultas = useQueryClient()
  const lista = useQuery(consultaLista(tipo))
  const [nuevo, setNuevo] = useState("")
  const refrescar = () => {
    void consultas.invalidateQueries({ queryKey: claveAdmin.listas })
    if (tipo === "distritos") void consultas.invalidateQueries({ queryKey: claves.distritos })
  }

  const crear = useMutation({
    mutationFn: () => crearEnLista(tipo, nuevo.trim()),
    onSuccess: () => {
      setNuevo("")
      refrescar()
    },
    onError: (e) => toast.error(mensajeDeError(e)),
  })

  return (
    <div className="flex flex-col gap-2">
      <form
        className="flex gap-2"
        onSubmit={(e) => {
          e.preventDefault()
          if (nuevo.trim()) crear.mutate()
        }}
      >
        <Input
          aria-label="Nombre nuevo"
          placeholder="Agregar…"
          value={nuevo}
          maxLength={80}
          onChange={(e) => setNuevo(e.target.value)}
          className="h-10 bg-white"
        />
        <Button type="submit" disabled={!nuevo.trim() || crear.isPending}>
          Agregar
        </Button>
      </form>
      <ul className="flex flex-col divide-y divide-borde">
        {lista.data?.map((elemento) => (
          <Fila key={elemento.id} tipo={tipo} elemento={elemento} alCambiar={refrescar} />
        ))}
      </ul>
    </div>
  )
}

function Fila({ tipo, elemento, alCambiar }: { tipo: TipoLista; elemento: ElementoLista; alCambiar: () => void }) {
  const [nombre, setNombre] = useState(elemento.nombre)
  const renombrar = useMutation({
    mutationFn: () => renombrarEnLista(tipo, elemento, nombre.trim()),
    onSuccess: () => {
      toast.success("Guardado.")
      alCambiar()
    },
    onError: (e) => toast.error(mensajeDeError(e)),
  })
  const activar = useMutation({
    mutationFn: () => activarEnLista(tipo, elemento.id, !elemento.activo),
    onSuccess: alCambiar,
    onError: (e) => toast.error(mensajeDeError(e)),
  })
  const cambio = nombre.trim() !== elemento.nombre && nombre.trim() !== ""

  return (
    <li className="flex items-center gap-2 py-2">
      <Input
        aria-label={`Nombre de ${elemento.nombre}`}
        value={nombre}
        maxLength={80}
        onChange={(e) => setNombre(e.target.value)}
        className={cn("h-9 flex-1 bg-white", !elemento.activo && "text-muted-foreground line-through")}
      />
      {cambio && (
        <Button size="sm" disabled={renombrar.isPending} onClick={() => renombrar.mutate()}>
          Guardar
        </Button>
      )}
      <Button variant="ghost" size="sm" disabled={activar.isPending} onClick={() => activar.mutate()}>
        {elemento.activo ? "Desactivar" : "Activar"}
      </Button>
    </li>
  )
}
