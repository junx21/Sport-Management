import '@testing-library/jest-dom/vitest';
import { afterAll, afterEach, beforeEach } from 'vitest';
import { cleanup } from '@testing-library/react';
import { mswServer, server } from './server';

// before any module creates the API client, so the client uses the intercepted fetch
mswServer.listen({ onUnhandledFrame: 'error' });

await import('../i18n');

beforeEach(async () => {
  const i18n = (await import('../i18n')).default;
  await i18n.changeLanguage('en');
});

afterEach(() => {
  cleanup();
  server.reset();
  localStorage.clear();
});

afterAll(() => mswServer.close());
