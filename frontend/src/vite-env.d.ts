/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** Base URL of the API. Empty in development (Vite proxy) and in Docker. */
  readonly VITE_API_BASE_URL?: string;
}
