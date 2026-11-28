/**
 * Dirección del backend. En desarrollo es http://localhost:8080 (sin proxy, para que
 * CORS y la cookie de sesión funcionen igual que en producción). En Render se define
 * VITE_API_URL=https://api.danisys.lat al construir.
 */
export const API_URL: string = (import.meta.env.VITE_API_URL ?? "http://localhost:8080").replace(/\/+$/, "")

/** Prefijo de todas las rutas de la API. */
export const API_BASE = `${API_URL}/api/v1`

/** Zona horaria del negocio: todas las fechas se muestran en hora de Lima. */
export const ZONA_HORARIA = "America/Lima"
