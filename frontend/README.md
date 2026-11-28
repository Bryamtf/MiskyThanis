# Misky Thani's — frontend

Tienda pública (`/`) y panel de administración (`/admin`) en una sola app. El panel se
descarga aparte: un cliente de la tienda nunca baja su código.

**Stack:** Vite + React 19 + TypeScript, React Router, TanStack Query, Zustand,
Tailwind 4 con componentes de shadcn/ui (Radix), React Hook Form + Zod, oxlint y Prettier,
Vitest + Testing Library. Fuentes instaladas con Fontsource (Fraunces, Nunito, Dancing Script).

## Desarrollo

```bash
npm install
npm run dev          # http://localhost:5173 (el backend solo acepta este origen)
```

El backend debe estar corriendo en `http://localhost:8080` (ver `backend/`). No hay proxy:
el frontend llama directo a la API, igual que en producción, así CORS y la cookie de
sesión se prueban de verdad.

| Comando             | Qué hace                                                     |
| ------------------- | ------------------------------------------------------------ |
| `npm run dev`       | Servidor de desarrollo                                       |
| `npm test`          | Pruebas (Vitest)                                             |
| `npm run lint`      | oxlint                                                       |
| `npm run format`    | Prettier                                                     |
| `npm run build`     | Revisa tipos y construye `dist/`                             |
| `npm run api:tipos` | Regenera `src/api/esquema.d.ts` desde el OpenAPI del backend |

## Tipos de la API

`src/api/esquema.d.ts` se genera del OpenAPI del backend (`/v3/api-docs`) con
`npm run api:tipos`, con el backend corriendo. Si cambia un DTO en Java, se regenera y
TypeScript marca lo que haya que ajustar. En las respuestas todos los campos vienen siempre;
los que pueden ser `null` están marcados en el backend con `@Nulable`. Los nombres cortos
están en `src/api/tipos.ts`.

`openapi-typescript` aún no funciona con TypeScript 7, así que el script lo corre con
`npx` y un TypeScript 5 aparte; no es una dependencia del proyecto.

## Piezas base (`src/`)

- `api/cliente.ts`: llamadas a `/api/v1`. Manda el token, renueva una sola vez si venció
  y convierte los errores en `ErrorApi` (con el `codigo` del backend) o `ErrorRed`.
- `api/sesion.ts`: el token de acceso vive solo en memoria; la renovación usa la cookie
  `mt_refresh`. Al abrir la app se recupera la sesión si la cookie sigue vigente.
- `hooks/useAntispam.ts` + `components/CampoTrampa.tsx`: token del formulario (tiempo
  mínimo) y campo trampa.
- `components/DespertarServidor.tsx`: "Cargando la tienda…" mientras Render despierta
  el backend.
- `lib/validacion.ts`: reglas de Zod con los mismos límites y mensajes que el backend.
- `lib/formato.ts`: soles, fechas en hora de Lima y celulares.

## Variables

Copia `.env.example` a `.env` solo si el backend no está en `http://localhost:8080`.
En Render: `VITE_API_URL=https://api.danisys.lat`.
