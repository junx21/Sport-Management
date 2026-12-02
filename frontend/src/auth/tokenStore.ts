import type { components } from '../api/schema';

type AuthResponse = components['schemas']['AuthResponse'];
export type CurrentUser = components['schemas']['UserResponse'];

const REFRESH_KEY = 'sportivo.refresh';
const USER_KEY = 'sportivo.user';
const LOCALE_KEY = 'sportivo.locale';

type Listener = (user: CurrentUser | null) => void;

/**
 * The access token (60 min, NFR-S2) lives only in memory. The refresh token is kept in
 * localStorage so the session survives a reload; it rotates on every use (ADR-04).
 */
let accessToken: string | null = null;
let accessTokenExpiresAt = 0;
const listeners = new Set<Listener>();

function read<T>(key: string): T | null {
  try {
    const raw = localStorage.getItem(key);
    return raw ? (JSON.parse(raw) as T) : null;
  } catch {
    return null;
  }
}

function write(key: string, value: unknown) {
  try {
    if (value === null) localStorage.removeItem(key);
    else localStorage.setItem(key, JSON.stringify(value));
  } catch {
    // storage may be unavailable (private mode); the session then lasts until reload
  }
}

export const tokenStore = {
  accessToken: () => accessToken,
  accessTokenExpiresSoon: () => !accessToken || accessTokenExpiresAt - Date.now() < 30_000,
  refreshToken: () => read<string>(REFRESH_KEY),
  user: () => read<CurrentUser>(USER_KEY),
  locale: (): string => read<string>(LOCALE_KEY) ?? navigator.language?.slice(0, 2) ?? 'es',
  setLocale(locale: string) {
    write(LOCALE_KEY, locale);
  },
  save(auth: AuthResponse) {
    accessToken = auth.accessToken;
    accessTokenExpiresAt = Date.now() + auth.expiresIn * 1000;
    write(REFRESH_KEY, auth.refreshToken);
    write(USER_KEY, auth.user);
    listeners.forEach((l) => l(auth.user));
  },
  updateUser(user: CurrentUser) {
    write(USER_KEY, user);
    listeners.forEach((l) => l(user));
  },
  clear() {
    accessToken = null;
    accessTokenExpiresAt = 0;
    write(REFRESH_KEY, null);
    write(USER_KEY, null);
    listeners.forEach((l) => l(null));
  },
  subscribe(listener: Listener) {
    listeners.add(listener);
    return () => {
      listeners.delete(listener);
    };
  },
};
