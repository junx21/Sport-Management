import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { ChildrenPage } from './ChildrenPage';
import { calls, server } from '../../test/server';
import { USER, loginAs, renderAt } from '../../test/render';
import { TEAM } from '../../test/fixtures';

const PARENT = { ...USER, id: 2, roles: ['PARENT' as const] };
const LEO = { playerId: 7, firstName: 'Leo', lastName: 'Gil', birthDate: '2013-05-20', status: 'APPROVED' as const, teamIds: [10] };
const EVA = { playerId: 8, firstName: 'Eva', lastName: 'Gil', birthDate: '2015-02-11', status: 'PENDING' as const, teamIds: [10] };

afterEach(() => vi.restoreAllMocks());

describe('my children (UC-04)', () => {
  function fakes(children: object[] = [LEO, EVA]) {
    server.on('GET', '/api/me/children', children);
    server.on('GET', '/api/teams/mine', [TEAM]);
  }

  it('lists the children with their team and the state of the link', async () => {
    loginAs(PARENT);
    fakes();
    renderAt(<ChildrenPage />);
    expect(await screen.findByText('Leo Gil')).toBeInTheDocument();
    expect(await screen.findByText(/20 May 2013 · Infantil A/)).toBeInTheDocument();
    expect(screen.getByText('pending')).toBeInTheDocument();
    // a pending link cannot be edited yet
    expect(screen.getAllByRole('button', { name: 'Edit details' })).toHaveLength(1);
  });

  it('corrects the data of a child', async () => {
    loginAs(PARENT);
    fakes();
    server.on('PATCH', '/api/players/{playerId}', null);
    renderAt(<ChildrenPage />);
    await userEvent.click(await screen.findByRole('button', { name: 'Edit details' }));
    const first = screen.getAllByLabelText('First name')[0];
    await userEvent.clear(first);
    await userEvent.type(first, 'Leonardo');
    await userEvent.click(screen.getByRole('button', { name: 'Save' }));
    await waitFor(() => expect(calls.find((c) => c.method === 'PATCH')).toMatchObject({
      path: '/api/players/7', body: { firstName: 'Leonardo', lastName: 'Gil', birthDate: '2013-05-20' },
    }));
  });

  it('adds another child to the team, with the consent of the guardian', async () => {
    loginAs(PARENT);
    fakes([LEO]);
    server.on('POST', '/api/teams/{teamId}/children', { id: 9 });
    server.on('POST', '/api/auth/refresh', { accessToken: 'a', tokenType: 'Bearer', expiresIn: 3600, refreshToken: 'r', user: PARENT });
    renderAt(<ChildrenPage />);
    await screen.findByText('Leo Gil');
    await userEvent.type(screen.getByLabelText('First name'), 'Eva');
    await userEvent.type(screen.getByLabelText('Last name'), 'Gil');
    await userEvent.type(screen.getByLabelText('Date of birth'), '2015-02-11');
    await userEvent.click(screen.getByRole('checkbox'));
    await userEvent.click(screen.getByRole('button', { name: 'Send request' }));
    await waitFor(() => expect(calls.find((c) => c.method === 'POST' && c.path === '/api/teams/10/children')?.body)
      .toEqual({ firstName: 'Eva', lastName: 'Gil', birthDate: '2015-02-11', guardianConsent: true }));
    expect(await screen.findByText(/Request sent/)).toBeInTheDocument();
  });

  it('links a player who is already in the squad', async () => {
    loginAs(PARENT);
    fakes([LEO]);
    server.on('GET', '/api/teams/{teamId}/squad', [
      { playerId: 12, firstName: 'Ana', lastName: 'Gil', hasAccount: false, under14: true },
    ]);
    server.on('POST', '/api/teams/{teamId}/children', { id: 12 });
    server.on('POST', '/api/auth/refresh', { accessToken: 'a', tokenType: 'Bearer', expiresIn: 3600, refreshToken: 'r', user: PARENT });
    renderAt(<ChildrenPage />);
    await screen.findByText('Leo Gil');
    await userEvent.click(screen.getByRole('button', { name: 'Already in the squad' }));
    await userEvent.selectOptions(await screen.findByLabelText('Player'), await screen.findByRole('option', { name: 'Ana Gil' }));
    await userEvent.click(screen.getByRole('checkbox'));
    await userEvent.click(screen.getByRole('button', { name: 'Send request' }));
    await waitFor(() => expect(calls.find((c) => c.method === 'POST' && c.path === '/api/teams/10/children')?.body)
      .toEqual({ existingPlayerId: 12, guardianConsent: true }));
  });

  it('erases the data of a child after confirmation (NFR-L1)', async () => {
    loginAs(PARENT);
    fakes([LEO]);
    server.on('DELETE', '/api/players/{playerId}/personal-data', null);
    vi.spyOn(globalThis, 'confirm').mockReturnValue(true);
    renderAt(<ChildrenPage />);
    await userEvent.click(await screen.findByRole('button', { name: 'Delete their data' }));
    await waitFor(() => expect(calls.some((c) => c.method === 'DELETE' && c.path === '/api/players/7/personal-data')).toBe(true));
  });

  it('explains that the first child needs an invitation', async () => {
    loginAs(PARENT);
    fakes([]);
    renderAt(<ChildrenPage />);
    expect(await screen.findByText('You have no children linked yet.')).toBeInTheDocument();
    expect(screen.getByText(/you need an invitation/)).toBeInTheDocument();
  });
});
