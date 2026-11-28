import { z } from "zod"

import type { LineaCarrito } from "@/api/pedidos"
import type { PedidoSolicitud } from "@/api/tipos"
import { normalizarCelular } from "@/lib/formato"
import { contrasena, correo, nombre, textoOpcional } from "@/lib/validacion"

/** Lo que se escribe en el formulario del checkout (todo texto, como en los inputs). */
export interface DatosCheckout {
  nombre: string
  telefono: string
  distritoId: string
  direccion: string
  referencia: string
  nota: string
  email: string
  crearCuenta: boolean
  password: string
}

export const DATOS_VACIOS: DatosCheckout = {
  nombre: "",
  telefono: "",
  distritoId: "",
  direccion: "",
  referencia: "",
  nota: "",
  email: "",
  crearCuenta: false,
  password: "",
}

/**
 * Reglas del checkout, iguales a las del backend (VistasPedidos.PedidoSolicitud).
 *
 * @param celularFijo con sesión el celular es el de la cuenta: no se pide ni se valida
 */
export function esquemaCheckout(celularFijo: boolean) {
  return z
    .object({
      nombre,
      telefono: z.string(),
      distritoId: z.string().min(1, "Elige tu distrito"),
      direccion: textoOpcional(200, "La dirección"),
      referencia: textoOpcional(200, "La referencia"),
      nota: textoOpcional(500, "La nota"),
      email: z.string().trim(),
      crearCuenta: z.boolean(),
      password: z.string(),
    })
    .superRefine((datos, ctx) => {
      if (!celularFijo && !normalizarCelular(datos.telefono)) {
        ctx.addIssue({
          code: "custom",
          path: ["telefono"],
          message: datos.telefono.trim() ? "Escribe un celular de 9 dígitos que empiece con 9" : "Escribe tu celular",
        })
      }
      if (datos.crearCuenta || datos.email) {
        const resultado = correo.safeParse(datos.email)
        if (!resultado.success) {
          ctx.addIssue({ code: "custom", path: ["email"], message: resultado.error.issues[0].message })
        }
      }
      if (datos.crearCuenta) {
        const resultado = contrasena.safeParse(datos.password)
        if (!resultado.success) {
          ctx.addIssue({
            code: "custom",
            path: ["password"],
            message: datos.password ? resultado.error.issues[0].message : "Escribe una contraseña para tu cuenta",
          })
        }
      }
    })
}

/**
 * Cuerpo de `POST /pedidos`. Los textos vacíos no se mandan; la contraseña solo va si se
 * marcó "Crear mi cuenta"; con sesión, el celular lo pone el backend (el de la cuenta).
 */
export function armarSolicitud(
  datos: DatosCheckout,
  lineas: LineaCarrito[],
  totalEsperado: number,
  celularFijo: boolean,
): PedidoSolicitud {
  const texto = (valor: string) => valor.trim() || undefined
  return {
    items: lineas,
    totalEsperado,
    nombre: datos.nombre.trim(),
    telefono: celularFijo ? undefined : (normalizarCelular(datos.telefono) ?? undefined),
    distritoId: Number(datos.distritoId),
    direccion: texto(datos.direccion),
    referencia: texto(datos.referencia),
    nota: texto(datos.nota),
    email: texto(datos.email),
    crearCuenta: datos.crearCuenta || undefined,
    password: datos.crearCuenta ? datos.password : undefined,
  }
}

/** Errores del backend que se arreglan en el carrito, no en el formulario. */
export const ERRORES_DEL_CARRITO = new Set([
  "PRECIOS_CAMBIARON",
  "STOCK_INSUFICIENTE",
  "PRODUCTO_NO_DISPONIBLE",
  "CANTIDAD_MAXIMA",
  "DEMASIADOS_PRODUCTOS",
  "PEDIDO_MINIMO",
])

/** Errores del backend que pertenecen a un campo del formulario. */
export const ERRORES_DE_CAMPO: Record<string, { campo: keyof DatosCheckout; mensaje?: string }> = {
  EMAIL_YA_REGISTRADO: {
    campo: "email",
    mensaje: "Ya existe una cuenta con ese correo. Inicia sesión para continuar; tu pedido se queda guardado.",
  },
  TELEFONO_YA_REGISTRADO: { campo: "telefono" },
  DISTRITO_INVALIDO: { campo: "distritoId" },
}

/** Lo que se recuerda entre el checkout y la pantalla de "pedido enviado". */
export function claveWhatsappPendiente(token: string): string {
  return `misky-abrir-whatsapp:${token}`
}
