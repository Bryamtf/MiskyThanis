import { Link } from "react-router"

import { Button } from "@/components/ui/button"

export function NoEncontrado() {
  return (
    <section className="flex flex-col items-center gap-4 py-16 text-center">
      <h1 className="text-3xl font-semibold">No encontramos esta página</h1>
      <p className="text-muted-foreground">Puede que el enlace esté incompleto o que la página ya no exista.</p>
      <Button asChild>
        <Link to="/">Volver a la tienda</Link>
      </Button>
    </section>
  )
}
