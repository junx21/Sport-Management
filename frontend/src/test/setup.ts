import '@testing-library/jest-dom/vitest';
import { afterEach, beforeEach } from 'vitest';
import { cleanup } from '@testing-library/react';
import { fakeFetch, server } from './server';

globalThis.fetch = fakeFetch as typeof fetch;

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
