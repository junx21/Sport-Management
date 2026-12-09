import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { AccountPage } from './AccountPage';
import { Layout } from '../../components/Layout';
import { calls, server } from '../../test/server';
import { USER, loginAs, renderAt } from '../../test/render';

afterEach(() => vi.restoreAllMocks());

describe('account', () => {
  it('turns off e-mail reminders (UC-14) and changes the language (NFR-U3)', async () => {
    loginAs();
    server.on('GET', '/api/me/children', []);
    server.on('PATCH', '/api/me', ({ body }) => ({ ...USER, ...(body as object) }));
    renderAt(<AccountPage />);
    await userEvent.click(screen.getByLabelText('Receive alerts and reminders by e-mail'));
    await waitFor(() => expect(calls.find((c) => c.method === 'PATCH')?.body).toEqual({ emailReminders: false }));
    await userEvent.selectOptions(screen.getByLabelText('Language'), 'es');
    expect(await screen.findByText('Mi cuenta')).toBeInTheDocument();
  });

  it('erases the account after confirmation (NFR-L1)', async () => {
    loginAs();
    server.on('GET', '/api/me/children', [{ playerId: 7, firstName: 'Leo', lastName: 'Gil', status: 'APPROVED', teamIds: [10] }]);
    server.on('DELETE', '/api/me', null);
    vi.spyOn(globalThis, 'confirm').mockReturnValue(true);
    renderAt(<AccountPage />);
    expect(await screen.findByText(/Leo Gil/)).toBeInTheDocument();
    await userEvent.click(screen.getAllByRole('button', { name: 'Delete my account' })[0]);
    await waitFor(() => expect(calls.some((c) => c.method === 'DELETE' && c.path === '/api/me')).toBe(true));
  });
});

describe('layout', () => {
  it('shows the navigation and the unread badge', async () => {
    loginAs();
    server.on('GET', '/api/notifications/unread-count', { count: 3 });
    renderAt(<Layout />);
    expect(await screen.findByLabelText('3 unread alerts')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /Calendar/ })).toBeInTheDocument();
    expect(screen.getByText('Carla Coach')).toBeInTheDocument();
  });
});
