/**
 * Minimal fake API for component tests. `fetch` is replaced in setup.ts (before the
 * API client is created) and every request is answered by the registered routes.
 */
type Handler = (req: { url: URL; body: unknown; request: Request }) => Response | Promise<Response> | unknown;

interface Route {
  method: string;
  pattern: RegExp;
  handler: Handler;
}

let routes: Route[] = [];
export const calls: { method: string; path: string; body: unknown }[] = [];

function toRegExp(path: string) {
  return new RegExp('^' + path.replace(/\{[^}]+\}/g, '[^/]+') + '$');
}

function on(method: string, path: string, handler: Handler): typeof server;
function on(method: string, path: string, response: object | null): typeof server;
function on(method: string, path: string, handler: Handler | object | null) {
  const h: Handler = typeof handler === 'function' ? (handler as Handler) : () => handler;
  routes.unshift({ method: method.toUpperCase(), pattern: toRegExp(path), handler: h });
  return server;
}

export const server = {
  on,
  reset() {
    routes = [];
    calls.length = 0;
  },
};

export function json(body: unknown, status = 200) {
  return new Response(status === 204 ? null : JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

export async function fakeFetch(input: RequestInfo | URL, init?: RequestInit): Promise<Response> {
  const request = input instanceof Request ? input : new Request(input, init);
  const url = new URL(request.url, 'http://localhost');
  const text = request.method === 'GET' ? '' : await request.clone().text().catch(() => '');
  let body: unknown;
  try {
    body = text ? JSON.parse(text) : undefined;
  } catch {
    body = text;
  }
  calls.push({ method: request.method, path: url.pathname, body });
  const route = routes.find((r) => r.method === request.method && r.pattern.test(url.pathname));
  if (!route) return json({ status: 404, code: 'NOT_FOUND', message: `No fake for ${request.method} ${url.pathname}` }, 404);
  const result = await route.handler({ url, body, request });
  return result instanceof Response ? result : json(result);
}
