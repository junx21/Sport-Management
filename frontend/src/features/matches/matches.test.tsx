import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import type { Schemas } from '../../api/client';
import { MatchesPage } from './MatchesPage';
import { outcomeOf, seasonRange, seasonStats } from './stats';
import { EventDetailPage } from '../calendar/EventDetailPage';
import { calls, server } from '../../test/server';
import { USER, loginAs, renderAt } from '../../test/render';
import { MATCH, STAFF, TEAM } from '../../test/fixtures';

const day = (n: number) => new Date(Date.now() + n * 86_400_000).toISOString();
const played = (id: number, daysAgo: number, opponent: string, score?: [number, number]): Schemas['EventView'] => ({
  ...MATCH, id, opponent, startsAt: day(-daysAgo), endsAt: day(-daysAgo + 0.1), availabilityDeadline: day(-daysAgo - 2),
  ...(score ? { goalsFor: score[0], goalsAgainst: score[1] } : {}),
});
const SEASON = [
  played(1, 28, 'CD Uno', [3, 1]),
  played(2, 21, 'CD Dos', [0, 0]),
  played(3, 14, 'CD Tres', [1, 2]),
  played(4, 7, 'CD Cuatro', [2, 0]),
  played(5, 1, 'CD Cinco'),
  { ...MATCH, id: 6, opponent: 'CF Rival' },
  { ...MATCH, id: 7, opponent: 'CD Anulado', status: 'CANCELLED' as const },
  { ...MATCH, id: 8, type: 'TRAINING' as const, opponent: undefined, homeAway: undefined },
];

describe('season summary', () => {
  it('counts wins, draws, losses and goals of the played matches', () => {
    const stats = seasonStats(SEASON);
    expect(stats).toMatchObject({ played: 4, won: 2, drawn: 1, lost: 1, goalsFor: 6, goalsAgainst: 3, withoutResult: 1 });
    expect(stats.form).toEqual(['W', 'D', 'L', 'W']);
    expect(stats.upcoming.map((e) => e.id)).toEqual([6]);
    expect(stats.results.map((e) => e.id)).toEqual([5, 4, 3, 2, 1]);
  });

  it('has no outcome without a result and keeps the last five in the form', () => {
    expect(outcomeOf(played(1, 3, 'X'))).toBeNull();
    const many = Array.from({ length: 7 }, (_, i) => played(i + 1, 20 - i, 'X', [i, 3]));
    expect(seasonStats(many).form).toEqual(['L', 'D', 'W', 'W', 'W']);
  });

  it('asks for the season of the team, never more than the API accepts', () => {
    const { from, to } = seasonRange(TEAM);
    expect(from.getFullYear()).toBe(2026);
    expect((to.getTime() - from.getTime()) / 86_400_000).toBeLessThanOrEqual(400);
    const long = seasonRange({ ...TEAM, seasonEnd: '2028-06-30' });
    expect((long.to.getTime() - long.from.getTime()) / 86_400_000).toBeLessThanOrEqual(400);
    const none = seasonRange(undefined);
    expect(none.to.getTime()).toBeGreaterThan(none.from.getTime());
  });
});

describe('matches screen', () => {
  function fakes(staff = STAFF) {
    server.on('GET', '/api/teams/mine', [TEAM]);
    server.on('GET', '/api/teams/{teamId}/staff', staff);
    server.on('GET', '/api/events', SEASON);
    server.on('GET', '/api/events/{eventId}/availability', {
      eventId: 6, deadline: MATCH.availabilityDeadline, open: true, fullList: true,
      counts: { available: 9, doubtful: 2, notAvailable: 1, noResponse: 3 }, players: [],
    });
  }

  it('shows the season summary and the next match to the coach', async () => {
    loginAs();
    fakes();
    renderAt(<MatchesPage />);
    const summary = await screen.findByRole('region', { name: 'Season summary' });
    expect(within(summary).getByText('Won').nextElementSibling).toHaveTextContent('2');
    expect(within(summary).getByText('Lost').nextElementSibling).toHaveTextContent('1');
    expect(within(summary).getByText('6 : 3')).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Next match' }).nextElementSibling).toHaveTextContent('Infantil A – CF Rival');
    expect(await screen.findByText('9 available')).toBeInTheDocument();
    expect(screen.getByText('1 played match has no result yet.')).toBeInTheDocument();
    expect(screen.queryByText('CD Anulado')).not.toBeInTheDocument();
  });

  it('the coach records the result of a played match', async () => {
    loginAs();
    fakes();
    server.on('PUT', '/api/events/{eventId}/result', ({ body }) => ({ ...SEASON[4], ...(body as object) }));
    renderAt(<MatchesPage />);
    await userEvent.click(await screen.findByRole('button', { name: 'Add result' }));
    await userEvent.type(screen.getByLabelText('Goals of Infantil A'), '4');
    await userEvent.type(screen.getByLabelText('Goals of CD Cinco'), '2');
    await userEvent.click(screen.getByRole('button', { name: 'Save result' }));
    await waitFor(() => expect(calls.find((c) => c.method === 'PUT')).toMatchObject({
      path: '/api/events/5/result', body: { goalsFor: 4, goalsAgainst: 2 },
    }));
  });

  it('families see the results but cannot change them', async () => {
    loginAs({ ...USER, id: 2, roles: ['PARENT'] });
    fakes();
    renderAt(<MatchesPage />);
    expect(await screen.findByText('3 – 1')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Add result' })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'New event' })).not.toBeInTheDocument();
    expect(screen.queryByText('9 available')).not.toBeInTheDocument();
  });

  it('explains when the user has no team', async () => {
    loginAs({ ...USER, roles: [] });
    server.on('GET', '/api/teams/mine', []);
    renderAt(<MatchesPage />);
    expect(await screen.findByText('You do not belong to any team yet.')).toBeInTheDocument();
  });

  it('the detail of a played match shows the score', async () => {
    loginAs();
    server.on('GET', '/api/events/{eventId}', SEASON[0]);
    server.on('GET', '/api/teams/{teamId}/staff', STAFF);
    server.on('GET', '/api/availability/mine', []);
    server.on('GET', '/api/events/{eventId}/availability', {
      eventId: 1, deadline: SEASON[0].availabilityDeadline, open: false, fullList: true,
      counts: { available: 0, doubtful: 0, notAvailable: 0, noResponse: 0 }, players: [],
    });
    renderAt(<EventDetailPage />, { path: '/events/:eventId', route: '/events/1' });
    expect(await screen.findByText('3 – 1')).toBeInTheDocument();
    expect(screen.getByText('Win')).toBeInTheDocument();
    expect(await screen.findByLabelText('Goals of Infantil A')).toHaveValue(3);
  });
});
