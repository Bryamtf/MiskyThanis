/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** Dirección del backend, por ejemplo https://api.danisys.lat (sin /api/v1). */
  readonly VITE_API_URL?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
