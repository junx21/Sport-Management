import type { ReactElement } from 'react';
import { render } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { AuthProvider } from '../auth/AuthContext';
import { tokenStore, type CurrentUser } from '../auth/tokenStore';

export const USER: CurrentUser = {
  id: 1, email: 'coach@test.com', fullName: 'Carla Coach', locale: 'en', emailReminders: true, roles: ['COACH'],
};

/** Logs a user in (tokens in the store) without calling the API. */
export function loginAs(user: CurrentUser = USER) {
  tokenStore.save({ accessToken: 'access', tokenType: 'Bearer', expiresIn: 3600, refreshToken: 'refresh', user });
}

/** Renders a page inside the same providers as main.tsx. */
export function renderAt(element: ReactElement, { path = '/', route = '/' }: { path?: string; route?: string } = {}) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } });
  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={[route]}>
        <AuthProvider>
          <Routes>
            <Route path={path} element={element} />
            <Route path="*" element={<p data-testid="location">navigated</p>} />
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    </QueryClientProvider>,
  );
}
