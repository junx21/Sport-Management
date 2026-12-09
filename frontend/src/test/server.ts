/**
 * Fake API for the component tests, built on MSW (Mock Service Worker, Section 5.1.1).
 * MSW intercepts every fetch to http://localhost/api; the routes registered with
 * `server.on` answer it, and every call is recorded in `calls` so tests can check what
 * the UI sent. Unknown routes answer 404 like the real API.
 */
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';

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

export function json(body: unknown, status = 200) {
  return status === 204 ? new HttpResponse(null, { status }) : HttpResponse.json(body as object, { status });
}

async function readBody(request: Request): Promise<unknown> {
  if (request.method === 'GET') return undefined;
  const text = await request.clone().text().catch(() => '');
  try {
    return text ? JSON.parse(text) : undefined;
  } catch {
    return text;
  }
}

/** One MSW handler dispatches to the routes registered by the test. */
export const mswServer = setupServer(
  http.all('http://localhost/api/*', async ({ request }) => {
    const url = new URL(request.url);
    const body = await readBody(request);
    calls.push({ method: request.method, path: url.pathname, body });
    const route = routes.find((r) => r.method === request.method && r.pattern.test(url.pathname));
    if (!route) {
      return json({ status: 404, code: 'NOT_FOUND', message: `No fake for ${request.method} ${url.pathname}` }, 404);
    }
    const result = await route.handler({ url, body, request });
    return result instanceof Response ? result : json(result);
  }),
);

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
