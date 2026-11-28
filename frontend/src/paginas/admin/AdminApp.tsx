import { Route, Routes } from "react-router"

import { DetalleCliente } from "@/paginas/admin/clientes/DetalleCliente"
import { Clientes } from "@/paginas/admin/clientes/Clientes"
import { Vacio } from "@/paginas/admin/componentes"
import { Configuracion } from "@/paginas/admin/configuracion/Configuracion"
import { DisenoAdmin } from "@/paginas/admin/DisenoAdmin"
import { Mas } from "@/paginas/admin/Mas"
import { DetallePedido } from "@/paginas/admin/pedidos/DetallePedido"
import { Pedidos } from "@/paginas/admin/pedidos/Pedidos"
import { EditorProducto } from "@/paginas/admin/productos/EditorProducto"
import { Productos } from "@/paginas/admin/productos/Productos"
import { RequiereAdmin } from "@/paginas/admin/RequiereAdmin"
import { Resumen } from "@/paginas/admin/resumen/Resumen"
import { Stock } from "@/paginas/admin/stock/Stock"

/**
 * Panel de administración (/admin/*). Se descarga aparte: un cliente de la tienda nunca
 * baja este código. Las rutas de aquí van dentro de /admin.
 */
export default function AdminApp() {
  return (
    <RequiereAdmin>
      <Routes>
        <Route element={<DisenoAdmin />}>
          <Route index element={<Resumen />} />
          <Route path="pedidos" element={<Pedidos />} />
          {/* El correo de "nuevo pedido" enlaza aquí (backend: TextosPedido.panelUrl). */}
          <Route path="pedidos/:id" element={<DetallePedido />} />
          <Route path="productos" element={<Productos />} />
          <Route path="productos/:id" element={<EditorProducto />} />
          <Route path="stock" element={<Stock />} />
          <Route path="clientes" element={<Clientes />} />
          <Route path="clientes/:id" element={<DetalleCliente />} />
          <Route path="configuracion" element={<Configuracion />} />
          <Route path="mas" element={<Mas />} />
          <Route path="*" element={<Vacio>Esta sección no existe.</Vacio>} />
        </Route>
      </Routes>
    </RequiereAdmin>
  )
}
