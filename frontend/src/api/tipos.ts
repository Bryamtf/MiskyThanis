/**
 * Nombres cortos para los tipos de la API. Salen de `esquema.d.ts`, que se genera del
 * OpenAPI del backend con `npm run api:tipos` (con el backend corriendo): si cambia un
 * DTO en Java, se regenera y TypeScript marca lo que haya que ajustar.
 */
import type { components } from "@/api/esquema"

type Esquemas = components["schemas"]

// Cuenta
export type PerfilUsuario = Esquemas["PerfilUsuario"]
export type SesionRespuesta = Esquemas["SesionRespuesta"]

// Tienda
export type EstadoTienda = Esquemas["EstadoTiendaRespuesta"]
export type Distrito = Esquemas["DistritoVista"]
export type TokenFormulario = Esquemas["TokenFormulario"]
