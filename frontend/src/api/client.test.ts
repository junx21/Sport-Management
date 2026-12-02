import { describe, expect, it } from 'vitest';
import { ApiError, client, unwrap } from './client';
import { tokenStore } from '../auth/tokenStore';
import { calls, json, server } from '../test/server';
import { USER, loginAs } from '../test/render';

describe('API client', () => {
  it('sends the access token and returns the data', async () => {
    loginAs();
    server.on('GET', '/api/teams/mine', []);
    await expect(unwrap(client.GET('/api/teams/mine'))).resolves.toEqual([]);
  });

  it('throws ApiError with the code of the server', async () => {
    loginAs();
    server.on('GET', '/api/me', () => json({ status: 403, code: 'FORBIDDEN', message: 'no' }, 403));
    const error = await unwrap(client.GET('/api/me')).catch((e) => e);
    expect(error).toBeInstanceOf(ApiError);
    expect(error.code).toBe('FORBIDDEN');
    expect(error.status).toBe(403);
  });

  it('refreshes the tokens once on 401 and repeats the request with its body', async () => {
    loginAs();
    let first = true;
    server.on('POST', '/api/clubs', ({ request }) => {
      if (first) {
        first = false;
        return json({ status: 401, code: 'UNAUTHENTICATED', message: '' }, 401);
      }
      expect(request.headers.get('Authorization')).toBe('Bearer new-access');
      return json({ id: 1, name: 'A', city: 'B', sport: 'FOOTBALL' }, 201);
    });
    server.on('POST', '/api/auth/refresh', {
      accessToken: 'new-access', tokenType: 'Bearer', expiresIn: 3600, refreshToken: 'new-refresh', user: USER,
    });
    const club = await unwrap(client.POST('/api/clubs', { body: { name: 'A', city: 'B' } }));
    expect(club.name).toBe('A');
    expect(tokenStore.refreshToken()).toBe('new-refresh');
    expect(calls.filter((c) => c.path === '/api/clubs').map((c) => c.body)).toEqual([
      { name: 'A', city: 'B' }, { name: 'A', city: 'B' },
    ]);
  });

  it('logs out when the refresh token is not valid any more', async () => {
    loginAs();
    server.on('GET', '/api/me', () => json({ status: 401, code: 'UNAUTHENTICATED', message: '' }, 401));
    server.on('POST', '/api/auth/refresh', () => json({ status: 401, code: 'BAD_CREDENTIALS', message: '' }, 401));
    await expect(unwrap(client.GET('/api/me'))).rejects.toBeInstanceOf(ApiError);
    expect(tokenStore.user()).toBeNull();
  });
});
