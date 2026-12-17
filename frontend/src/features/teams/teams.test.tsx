import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { TeamsPage } from './TeamsPage';
import { TeamMembersPage } from './TeamMembersPage';
import { ClubPage } from '../club/ClubPage';
import { calls, server } from '../../test/server';
import { USER, loginAs, renderAt } from '../../test/render';
import { STAFF, TEAM } from '../../test/fixtures';

describe('teams and club (UC-02)', () => {
  it('lists my teams; coaches, players and families cannot create a club', async () => {
    loginAs();
    server.on('GET', '/api/teams/mine', [TEAM]);
    renderAt(<TeamsPage />);
    expect(await screen.findByText('Infantil A')).toBeInTheDocument();
    expect(screen.queryByText('Create a club')).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Manage club' })).not.toBeInTheDocument();
  });

  it('the manager creates teams from the club screen', async () => {
    loginAs({ ...USER, roles: ['MANAGER'] });
    server.on('GET', '/api/clubs/mine', [{ id: 1, name: 'CD Test', city: 'Madrid', sport: 'FOOTBALL' }]);
    server.on('GET', '/api/seasons', [{ id: 1, label: '2026/27', startDate: '2026-08-01', endDate: '2027-06-30' }]);
    server.on('GET', '/api/clubs/{clubId}/teams', [TEAM]);
    server.on('POST', '/api/clubs/{clubId}/teams', TEAM);
    renderAt(<ClubPage />);
    expect(await screen.findByText('Infantil A')).toBeInTheDocument();
    expect(screen.getByText('1 team')).toBeInTheDocument();
    await userEvent.selectOptions(await screen.findByLabelText('Season'), '1');
    await userEvent.type(screen.getByLabelText('Team name'), 'Alevín B');
    await userEvent.type(screen.getByLabelText('Category'), 'U12');
    await userEvent.click(screen.getByRole('button', { name: 'Create team' }));
    await waitFor(() => expect(calls.find((c) => c.path === '/api/clubs/1/teams' && c.method === 'POST')?.body)
      .toEqual({ seasonId: 1, name: 'Alevín B', category: 'U12' }));
  });

  it('the manager assigns a coach, and nobody else opens the club screen', async () => {
    loginAs({ ...USER, roles: ['MANAGER'] });
    server.on('GET', '/api/clubs/mine', [{ id: 1, name: 'CD Test', city: 'Madrid', sport: 'FOOTBALL' }]);
    server.on('GET', '/api/seasons', []);
    server.on('GET', '/api/clubs/{clubId}/teams', [TEAM]);
    server.on('POST', '/api/teams/{teamId}/staff', null);
    server.on('POST', '/api/auth/refresh', { accessToken: 'a', tokenType: 'Bearer', expiresIn: 3600, refreshToken: 'r', user: { ...USER, roles: ['MANAGER'] } });
    const view = renderAt(<ClubPage />);
    await screen.findByRole('option', { name: 'Infantil A (2026/27)' });
    await userEvent.selectOptions(screen.getByLabelText('Team'), '10');
    await userEvent.type(screen.getByLabelText('E-mail'), 'nuevo@test.com');
    await userEvent.click(screen.getByRole('button', { name: 'Assign' }));
    await waitFor(() => expect(calls.find((c) => c.path === '/api/teams/10/staff')?.body).toEqual({ email: 'nuevo@test.com' }));
    view.unmount();

    loginAs();
    renderAt(<ClubPage />);
    expect(await screen.findByText(/Only the manager/)).toBeInTheDocument();
  });

  it('somebody without a team can create a club and becomes its manager', async () => {
    loginAs({ ...USER, roles: [] });
    server.on('GET', '/api/teams/mine', []);
    server.on('POST', '/api/clubs', { id: 1, name: 'CD Nuevo', city: 'Getafe', sport: 'FOOTBALL' });
    server.on('POST', '/api/auth/refresh', { accessToken: 'a', tokenType: 'Bearer', expiresIn: 3600, refreshToken: 'r', user: { ...USER, roles: ['MANAGER'] } });
    renderAt(<TeamsPage />);
    expect(await screen.findByText('You do not belong to any team yet.')).toBeInTheDocument();
    await userEvent.type(screen.getByLabelText('Club name'), 'CD Nuevo');
    await userEvent.type(screen.getByLabelText('City'), 'Getafe');
    await userEvent.click(screen.getByRole('button', { name: 'Create club' }));
    await waitFor(() => expect(calls.find((c) => c.path === '/api/clubs')?.body).toEqual({ name: 'CD Nuevo', city: 'Getafe' }));
    expect(await screen.findByTestId('location')).toBeInTheDocument();
  });
});

describe('team members (UC-03, UC-04)', () => {
  it('the coach invites, sees pending invitations and approves parents', async () => {
    loginAs();
    server.on('GET', '/api/teams/{teamId}', TEAM);
    server.on('GET', '/api/teams/{teamId}/squad', [
      { playerId: 7, firstName: 'Leo', lastName: 'Gil', shirtNumber: 9, preferredPosition: 'FW', hasAccount: false, under14: true },
    ]);
    server.on('GET', '/api/teams/{teamId}/staff', STAFF);
    server.on('GET', '/api/teams/{teamId}/invitations', [{ id: 1, teamId: 10, email: 'p@test.com', role: 'PLAYER', expiresAt: '2030-01-01T00:00:00Z' }]);
    server.on('GET', '/api/teams/{teamId}/parent-links', [
      { parentUserId: 5, parentName: 'Paula', parentEmail: 'paula@test.com', playerId: 7, playerName: 'Leo Gil', status: 'PENDING', consentAt: '2026-12-01T00:00:00Z' },
    ]);
    server.on('GET', '/api/teams/{teamId}/absences', []);
    server.on('POST', '/api/teams/{teamId}/invitations', []);
    server.on('POST', '/api/parent-links/{parentUserId}/{playerId}/approve', null);
    renderAt(<TeamMembersPage />, { path: '/teams/:teamId/members', route: '/teams/10/members' });

    expect(await screen.findByText('Leo Gil')).toBeInTheDocument();
    expect(screen.getByText('9')).toBeInTheDocument();
    expect(await screen.findByText('p@test.com')).toBeInTheDocument();
    await userEvent.type(screen.getByLabelText('E-mail addresses'), 'a@test.com, b@test.com');
    await userEvent.click(screen.getByRole('button', { name: 'Send invitations' }));
    await waitFor(() => expect(calls.find((c) => c.method === 'POST' && c.path.endsWith('/invitations'))?.body)
      .toEqual({ role: 'PLAYER', emails: ['a@test.com', 'b@test.com'] }));
    await userEvent.click(screen.getByRole('button', { name: 'Approve' }));
    await waitFor(() => expect(calls.some((c) => c.path === '/api/parent-links/5/7/approve')).toBe(true));
  });

  it('members do not see the coach tools', async () => {
    loginAs({ ...USER, id: 2 });
    server.on('GET', '/api/teams/{teamId}', TEAM);
    server.on('GET', '/api/teams/{teamId}/squad', []);
    server.on('GET', '/api/teams/{teamId}/staff', STAFF);
    renderAt(<TeamMembersPage />, { path: '/teams/:teamId/members', route: '/teams/10/members' });
    expect(await screen.findByText('Carla Coach')).toBeInTheDocument();
    expect(screen.queryByText('Invite to the team')).not.toBeInTheDocument();
  });
});
