import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { client, unwrap, type Schemas } from '../api/client';
import { tokenStore, type CurrentUser } from './tokenStore';
import i18n from '../i18n';

interface AuthState {
  user: CurrentUser | null;
  login: (email: string, password: string) => Promise<void>;
  register: (data: Schemas['RegisterRequest']) => Promise<void>;
  logout: () => Promise<void>;
  /** Asks for new tokens: roles change after creating a club or accepting an invitation. */
  reloadRoles: () => Promise<void>;
  hasRole: (role: Schemas['Role']) => boolean;
}

const AuthContext = createContext<AuthState | null>(null);

function applyLocale(user: CurrentUser | null) {
  if (user && i18n.language !== user.locale) void i18n.changeLanguage(user.locale);
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<CurrentUser | null>(() =>
    tokenStore.refreshToken() ? tokenStore.user() : null,
  );

  useEffect(() => tokenStore.subscribe(setUser), []);
  useEffect(() => applyLocale(user), [user]);

  const value = useMemo<AuthState>(() => {
    const save = (auth: Schemas['AuthResponse']) => tokenStore.save(auth);
    return {
      user,
      async login(email, password) {
        save(await unwrap(client.POST('/api/auth/login', { body: { email, password } })));
      },
      async register(data) {
        save(await unwrap(client.POST('/api/auth/register', { body: data })));
      },
      async logout() {
        const refreshToken = tokenStore.refreshToken();
        tokenStore.clear();
        if (refreshToken) await client.POST('/api/auth/logout', { body: { refreshToken } }).catch(() => undefined);
      },
      async reloadRoles() {
        const refreshToken = tokenStore.refreshToken();
        if (!refreshToken) return;
        save(await unwrap(client.POST('/api/auth/refresh', { body: { refreshToken } })));
      },
      hasRole: (role) => user?.roles.includes(role) ?? false,
    };
  }, [user]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
