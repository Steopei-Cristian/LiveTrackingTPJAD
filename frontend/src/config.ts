/**
 * Runtime settings read from Vite environment variables, with local-development defaults.
 * Everything the browser needs to reach the backend; all traffic goes through the gateway.
 */
export const config = {
  /** Base URL of the gateway's REST API (`VITE_API_URL`), without a trailing slash. */
  apiUrl: import.meta.env.VITE_API_URL ?? 'http://localhost:8080',
  /** WebSocket (STOMP) endpoint of the gateway (`VITE_WS_URL`) used for live positions and notifications. */
  wsUrl: import.meta.env.VITE_WS_URL ?? 'ws://localhost:8080/ws',
  /** Public Mapbox access token (`VITE_MAPBOX_TOKEN`) for map tiles and geocoding; empty when unset. */
  mapboxToken: import.meta.env.VITE_MAPBOX_TOKEN ?? '',
}
