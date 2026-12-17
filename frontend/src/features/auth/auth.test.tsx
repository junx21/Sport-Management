import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { LoginPage } from './LoginPage';
import { RegisterPage } from './RegisterPage';
import { InvitePage } from './InvitePage';
import { json, server, calls } from '../../test/server';
import { USER, loginAs, renderAt } from '../../test/render';

const AUTH = { accessToken: 'a', tokenType: 'Bearer', expiresIn: 3600, refreshToken: 'r', user: USER };

describe('login (UC-01)', () => {
  it('logs in and goes to the calendar', async () => {
    server.on('POST', '/api/auth/login', AUTH);
    renderAt(<LoginPage />, { path: '/login', route: '/login' });
    await userEvent.type(screen.getByLabelText('E-mail'), 'coach@test.com');
    await userEvent.type(screen.getByLabelText('Password'), 'Secret123');
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }));
    expect(await screen.findByTestId('location')).toBeInTheDocument();
  });

  it('shows the translated error of the server', async () => {
    server.on('POST', '/api/auth/login', () => json({ status: 423, code: 'ACCOUNT_LOCKED', message: 'x' }, 423));
    renderAt(<LoginPage />, { path: '/login', route: '/login' });
    await userEvent.type(screen.getByLabelText('E-mail'), 'coach@test.com');
    await userEvent.type(screen.getByLabelText('Password'), 'bad');
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Too many failed attempts');
  });
});

describe('register (UC-01)', () => {
  it('checks the password rule before calling the API', async () => {
    server.on('POST', '/api/auth/register', AUTH);
    renderAt(<RegisterPage />, { path: '/register', route: '/register' });
    await userEvent.type(screen.getByLabelText('Full name'), 'Ana');
    await userEvent.type(screen.getByLabelText('E-mail'), 'ana@test.com');
    await userEvent.type(screen.getByLabelText(/^Password/), 'onlyletters');
    expect(screen.getByRole('button', { name: 'Sign up' })).toBeDisabled();
    await userEvent.type(screen.getByLabelText(/^Password/), '1');
    await userEvent.click(screen.getByRole('button', { name: 'Sign up' }));
    await waitFor(() => expect(calls.some((c) => c.path === '/api/auth/register')).toBe(true));
    expect(calls.find((c) => c.path === '/api/auth/register')?.body).toMatchObject({ locale: 'en', email: 'ana@test.com' });
  });
});

describe('invitation (UC-03, UC-04)', () => {
  const preview = { teamName: 'Infantil A', clubName: 'CD Test', email: 'mum@test.com', role: 'PARENT', expiresAt: '2030-01-01T00:00:00Z', usable: true };

  it('asks guests to sign up first', async () => {
    server.on('GET', '/api/public/invitations/{token}', preview);
    renderAt(<InvitePage />, { path: '/invite/:token', route: '/invite/abc' });
    expect(await screen.findByText('Invitation to Infantil A')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Sign up' })).toBeInTheDocument();
  });

  it('a parent registers the child with consent', async () => {
    loginAs({ ...USER, roles: [] });
    server.on('GET', '/api/public/invitations/{token}', preview);
    server.on('POST', '/api/invitations/{token}/accept', { teamId: 10 });
    server.on('POST', '/api/auth/refresh', AUTH);
    renderAt(<InvitePage />, { path: '/invite/:token', route: '/invite/abc' });
    await userEvent.type(await screen.findByLabelText('First name'), 'Leo');
    await userEvent.type(screen.getByLabelText('Last name'), 'Gil');
    await userEvent.type(screen.getByLabelText('Date of birth'), '2015-04-04');
    await userEvent.click(screen.getByRole('checkbox'));
    await userEvent.click(screen.getByRole('button', { name: 'Accept invitation' }));
    expect(await screen.findByTestId('location')).toBeInTheDocument();
    expect(calls.find((c) => c.path === '/api/invitations/abc/accept')?.body).toMatchObject({
      firstName: 'Leo', birthDate: '2015-04-04', guardianConsent: true,
    });
  });

  it('shows used invitations as not usable', async () => {
    server.on('GET', '/api/public/invitations/{token}', { ...preview, usable: false });
    renderAt(<InvitePage />, { path: '/invite/:token', route: '/invite/abc' });
    expect(await screen.findByText(/has been used or has expired/)).toBeInTheDocument();
  });
});
