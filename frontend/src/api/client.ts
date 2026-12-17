import createClient, { type Middleware } from 'openapi-fetch';
import type { components, paths } from './schema';
import { tokenStore } from '../auth/tokenStore';

export type Schemas = components['schemas'];

export const API_BASE_URL: string = import.meta.env.VITE_API_BASE_URL ?? '';
const baseUrl = API_BASE_URL;

/** Error thrown by every API call that does not return 2xx. `code` is translated by the UI. */
export class ApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly fieldErrors?: Record<string, string>;

  constructor(status: number, body: Partial<Schemas['ApiError']> | undefined) {
    super(body?.message ?? `HTTP ${status}`);
    this.status = status;
    this.code = body?.code ?? (status === 0 ? 'NETWORK' : `HTTP_${status}`);
    this.fieldErrors = body?.fieldErrors;
  }
}

let refreshing: Promise<boolean> | null = null;

/** Rotates the refresh token once, even if several requests get a 401 at the same time. */
async function refreshTokens(): Promise<boolean> {
  const refreshToken = tokenStore.refreshToken();
  if (!refreshToken) return false;
  refreshing ??= fetch(`${baseUrl}/api/auth/refresh`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ refreshToken }),
  })
    .then(async (res) => {
      if (!res.ok) {
        tokenStore.clear();
        return false;
      }
      tokenStore.save((await res.json()) as Schemas['AuthResponse']);
      return true;
    })
    .catch(() => false)
    .finally(() => {
      refreshing = null;
    });
  return refreshing;
}

/** Copies of the requests, so they can be sent again after a refresh (a body can be read only once). */
const copies = new WeakMap<Request, Request>();

const authMiddleware: Middleware = {
  async onRequest({ request }) {
    const isAuthCall = request.url.includes('/api/auth/');
    // after a reload, or close to expiry, get a new access token before calling the API
    if (!isAuthCall && tokenStore.refreshToken() && tokenStore.accessTokenExpiresSoon()) {
      await refreshTokens();
    }
    const token = tokenStore.accessToken();
    if (token) request.headers.set('Authorization', `Bearer ${token}`);
    request.headers.set('Accept-Language', tokenStore.locale());
    if (!isAuthCall) copies.set(request, request.clone());
    return request;
  },
  async onResponse({ request, response }) {
    if (response.status !== 401 || request.url.includes('/api/auth/')) return response;
    const copy = copies.get(request);
    if (!copy || !(await refreshTokens())) return response;
    copy.headers.set('Authorization', `Bearer ${tokenStore.accessToken()}`);
    return fetch(copy);
  },
};

export const client = createClient<paths>({ baseUrl });
client.use(authMiddleware);

/** Unwraps an openapi-fetch result: returns the data or throws ApiError. */
export async function unwrap<T>(
  promise: Promise<{ data?: T; error?: unknown; response: Response }>,
): Promise<T> {
  let result;
  try {
    result = await promise;
  } catch {
    throw new ApiError(0, undefined);
  }
  if (!result.response.ok) {
    throw new ApiError(result.response.status, result.error as Partial<Schemas['ApiError']>);
  }
  return result.data as T;
}
