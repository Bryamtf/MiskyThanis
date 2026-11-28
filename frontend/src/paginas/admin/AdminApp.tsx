/**
 * Panel de administración. Se descarga aparte (import diferido en las rutas): un cliente
 * de la tienda nunca baja este código. Las pantallas llegan en la etapa F4.
 */
export default function AdminApp() {
  return (
    <main className="mx-auto flex min-h-dvh max-w-5xl flex-col items-center justify-center gap-3 px-4 text-center">
      <h1 className="text-3xl font-semibold">Panel de administración</h1>
      <p className="text-muted-foreground">Resumen, pedidos, productos, stock, clientes y configuración.</p>
    </main>
  )
}
