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
    server.on('PATCH', '/api/me', ({ body }) => ({ ...USER, ...(body as object) }));
    renderAt(<AccountPage />);
    await userEvent.click(screen.getByLabelText('Receive alerts and reminders by e-mail'));
    await waitFor(() => expect(calls.find((c) => c.method === 'PATCH')?.body).toEqual({ emailReminders: false }));
    await userEvent.selectOptions(screen.getByLabelText('Language'), 'es');
    expect(await screen.findByText('Mi cuenta')).toBeInTheDocument();
  });

  it('lets the user change the name the team sees', async () => {
    loginAs();
    server.on('PATCH', '/api/me', ({ body }) => ({ ...USER, ...(body as object) }));
    renderAt(<AccountPage />);
    const name = screen.getByLabelText('Full name');
    expect(screen.getByRole('button', { name: 'Save name' })).toBeDisabled();
    await userEvent.clear(name);
    await userEvent.type(name, 'Carla Ruiz');
    await userEvent.click(screen.getByRole('button', { name: 'Save name' }));
    await waitFor(() => expect(calls.find((c) => c.method === 'PATCH')?.body).toEqual({ fullName: 'Carla Ruiz' }));
    expect(await screen.findByText('Name saved.')).toBeInTheDocument();
    expect(screen.getByText('Carla Ruiz')).toBeInTheDocument();
  });

  it('changes the password in its own section', async () => {
    loginAs();
    server.on('POST', '/api/me/password', null);
    renderAt(<AccountPage />);
    expect(screen.queryByLabelText('Current password')).not.toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Password' }));
    await userEvent.type(screen.getByLabelText('Current password'), 'Password1');
    await userEvent.type(screen.getByLabelText('New password'), 'Password2');
    await userEvent.click(screen.getByRole('button', { name: 'Change password' }));
    await waitFor(() => expect(calls.find((c) => c.path === '/api/me/password')?.body)
      .toEqual({ currentPassword: 'Password1', newPassword: 'Password2' }));
    expect(await screen.findByText(/Password changed/)).toBeInTheDocument();
  });

  it('erases the account after confirmation (NFR-L1)', async () => {
    loginAs();
    server.on('DELETE', '/api/me', null);
    vi.spyOn(globalThis, 'confirm').mockReturnValue(true);
    renderAt(<AccountPage />);
    await userEvent.click(screen.getByRole('button', { name: 'Delete my account' }));
    await userEvent.click(screen.getAllByRole('button', { name: 'Delete my account' })[1]);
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
    expect(screen.getByRole('link', { name: /Matches/ })).toBeInTheDocument();
    // "Children" is for parents and "Club" for managers
    expect(screen.queryByRole('link', { name: /Children/ })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /^Club$/ })).not.toBeInTheDocument();
  });

  it('shows the entries of the role', async () => {
    loginAs({ ...USER, roles: ['PARENT', 'MANAGER'] });
    server.on('GET', '/api/notifications/unread-count', { count: 0 });
    renderAt(<Layout />);
    expect(screen.getByRole('link', { name: /Children/ })).toHaveAttribute('href', '/children');
    expect(screen.getByRole('link', { name: /^Club$/ })).toHaveAttribute('href', '/club');
  });
});
