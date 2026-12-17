import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { EventDetailPage } from '../calendar/EventDetailPage';
import { AbsencesPage } from './AbsencesPage';
import { calls, server } from '../../test/server';
import { USER, loginAs, renderAt } from '../../test/render';
import { MATCH, STAFF, TEAM } from '../../test/fixtures';

const PARENT = { ...USER, id: 2, roles: ['PARENT' as const] };
const answer = { eventId: 100, playerId: 7, playerName: 'Leo Gil', status: 'NO_RESPONSE' as const, fromAbsence: false };
const counts = { available: 3, doubtful: 1, notAvailable: 0, noResponse: 10 };

function eventFakes(staff = STAFF) {
  server.on('GET', '/api/events/{eventId}', MATCH);
  server.on('GET', '/api/teams/{teamId}/staff', staff);
  server.on('GET', '/api/availability/mine', [answer]);
  server.on('GET', '/api/events/{eventId}/availability', {
    eventId: 100, deadline: MATCH.availabilityDeadline, open: true, fullList: false, counts, players: [answer],
  });
  server.on('GET', '/api/events/{eventId}/callup/mine', { eventId: 100, published: false, players: [] });
  server.on('PUT', '/api/events/{eventId}/availability/{playerId}', ({ body }) => ({ ...answer, ...(body as object) }));
}

describe('answer availability (UC-08, NFR-U1)', () => {
  it('a parent answers for the child with one tap', async () => {
    loginAs(PARENT);
    eventFakes();
    renderAt(<EventDetailPage />, { path: '/events/:eventId', route: '/events/100' });
    await userEvent.click(await screen.findByRole('button', { name: 'Available' }));
    await waitFor(() => expect(calls.some((c) => c.method === 'PUT')).toBe(true));
    expect(calls.find((c) => c.method === 'PUT')).toMatchObject({
      path: '/api/events/100/availability/7', body: { status: 'AVAILABLE' },
    });
    expect(screen.getByText('3 available')).toBeInTheDocument();
  });

  it('"not available" asks for the mandatory reason', async () => {
    loginAs(PARENT);
    eventFakes();
    renderAt(<EventDetailPage />, { path: '/events/:eventId', route: '/events/100' });
    await userEvent.click(await screen.findByRole('button', { name: 'Not available' }));
    await userEvent.selectOptions(screen.getByLabelText('Reason'), 'MEDICAL');
    expect(screen.getAllByText(/only visible to the coach and the family/).length).toBeGreaterThan(0);
    await userEvent.click(screen.getByRole('button', { name: 'Confirm' }));
    await waitFor(() => expect(calls.find((c) => c.method === 'PUT')?.body)
      .toEqual({ status: 'NOT_AVAILABLE', reasonCategory: 'MEDICAL' }));
  });

  it('the coach sees the actions of the event', async () => {
    loginAs();
    eventFakes();
    renderAt(<EventDetailPage />, { path: '/events/:eventId', route: '/events/100' });
    expect(await screen.findByRole('link', { name: 'Call-up' })).toHaveAttribute('href', '/events/100/callup');
    expect(screen.getByRole('link', { name: 'Edit' })).toBeInTheDocument();
  });
});

describe('absences (UC-09)', () => {
  const absence = { id: 1, playerId: 7, playerName: 'Leo Gil', startDate: '2026-12-01', endDate: '2026-12-03', category: 'HOLIDAY' as const };

  it('registers an absence for my child', async () => {
    loginAs(PARENT);
    server.on('GET', '/api/me/players', [{ playerId: 7, name: 'Leo Gil', self: false }]);
    server.on('GET', '/api/players/{playerId}/absences', [absence]);
    server.on('POST', '/api/players/{playerId}/absences', { id: 2 });
    renderAt(<AbsencesPage />);
    expect(await screen.findByText('Leo Gil')).toBeInTheDocument();
    expect(screen.getByText(/1 Dec 2026/)).toBeInTheDocument();
    await userEvent.type(screen.getByLabelText('From'), '2026-12-10');
    await userEvent.type(screen.getByLabelText('To'), '2026-12-20');
    await userEvent.selectOptions(screen.getByLabelText('Type'), 'INJURY');
    await userEvent.click(screen.getByRole('button', { name: 'Register' }));
    await waitFor(() => expect(calls.find((c) => c.method === 'POST')).toMatchObject({
      path: '/api/players/7/absences', body: { startDate: '2026-12-10', endDate: '2026-12-20', category: 'INJURY' },
    }));
  });

  it('modifies a registered absence', async () => {
    loginAs(PARENT);
    server.on('GET', '/api/me/players', [{ playerId: 7, name: 'Leo Gil', self: false }]);
    server.on('GET', '/api/players/{playerId}/absences', [absence]);
    server.on('PUT', '/api/absences/{absenceId}', ({ body }) => ({ ...absence, ...(body as object) }));
    renderAt(<AbsencesPage />);
    await userEvent.click(await screen.findByRole('button', { name: 'Modify the absence of Leo Gil' }));
    expect(screen.getByRole('heading', { name: 'Modify absence' })).toBeInTheDocument();
    expect(screen.getByLabelText('From')).toHaveValue('2026-12-01');
    const to = screen.getByLabelText('To');
    await userEvent.clear(to);
    await userEvent.type(to, '2026-12-05');
    await userEvent.selectOptions(screen.getByLabelText('Type'), 'ILLNESS');
    await userEvent.click(screen.getByRole('button', { name: 'Save changes' }));
    await waitFor(() => expect(calls.find((c) => c.method === 'PUT')).toMatchObject({
      path: '/api/absences/1', body: { startDate: '2026-12-01', endDate: '2026-12-05', category: 'ILLNESS' },
    }));
    expect(await screen.findByRole('heading', { name: 'Register absence' })).toBeInTheDocument();
  });

  it('removes an absence after confirmation', async () => {
    loginAs(PARENT);
    server.on('GET', '/api/me/players', [{ playerId: 7, name: 'Leo Gil', self: false }]);
    server.on('GET', '/api/players/{playerId}/absences', [absence]);
    server.on('DELETE', '/api/absences/{absenceId}', null);
    const confirm = vi.spyOn(globalThis, 'confirm').mockReturnValue(true);
    renderAt(<AbsencesPage />);
    await userEvent.click(await screen.findByRole('button', { name: 'Remove the absence of Leo Gil' }));
    await waitFor(() => expect(calls.some((c) => c.method === 'DELETE' && c.path === '/api/absences/1')).toBe(true));
    confirm.mockRestore();
  });

  it('the coach sees the absences that players and families registered', async () => {
    loginAs();
    server.on('GET', '/api/me/players', []);
    server.on('GET', '/api/teams/mine', [TEAM]);
    server.on('GET', '/api/teams/{teamId}/staff', STAFF);
    server.on('GET', '/api/teams/{teamId}/squad', [
      { playerId: 7, firstName: 'Leo', lastName: 'Gil', hasAccount: false, under14: true },
    ]);
    server.on('GET', '/api/teams/{teamId}/absences', [{ ...absence, note: 'Viaje familiar' }]);
    renderAt(<AbsencesPage />);
    expect(await screen.findByRole('heading', { name: 'Absences of Infantil A' })).toBeInTheDocument();
    expect(await screen.findByText('Viaje familiar')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Modify the absence of Leo Gil' })).toBeInTheDocument();
  });

  it('explains when there are no players', async () => {
    loginAs({ ...USER, roles: [] });
    server.on('GET', '/api/me/players', []);
    renderAt(<AbsencesPage />);
    expect(await screen.findByText(/no players in your care/)).toBeInTheDocument();
  });
});
