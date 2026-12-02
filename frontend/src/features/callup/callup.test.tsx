import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { CallUpBuilderPage } from './CallUpBuilderPage';
import { MyCallUpCard } from './MyCallUpCard';
import { calls, server } from '../../test/server';
import { loginAs, renderAt } from '../../test/render';
import { boardPlayers } from '../../test/fixtures';
import type { Schemas } from '../../api/client';

const kickOff = new Date(Date.now() + 5 * 86_400_000).toISOString();

function board(players: Schemas['BoardPlayer'][], extra: Partial<Schemas['CallUpBoard']> = {}): Schemas['CallUpBoard'] {
  return { eventId: 100, kickOff, selectedCount: players.filter((p) => p.selected).length, players, ...extra };
}

afterEach(() => vi.restoreAllMocks());

describe('call-up builder (UC-10)', () => {
  it('needs 11 players and a meeting point before publishing', async () => {
    loginAs();
    const players = [...boardPlayers(12), { ...boardPlayers(1, 'NOT_AVAILABLE')[0], playerId: 99, name: 'Injured' }];
    server.on('GET', '/api/events/{eventId}/callup', board(players));
    server.on('POST', '/api/events/{eventId}/callup/publish', board(players, { status: 'PUBLISHED' }));
    renderAt(<CallUpBuilderPage />, { path: '/events/:eventId/callup', route: '/events/100/callup' });

    const publish = await screen.findByRole('button', { name: 'Publish call-up' });
    for (let i = 1; i <= 11; i++) await userEvent.click(screen.getByLabelText(`${i}. Player ${i}`));
    expect(screen.getByText('11 selected (between 11 and 18)')).toBeInTheDocument();
    expect(publish).toBeDisabled();

    // a not-available player needs an explicit confirmation
    const confirm = vi.spyOn(globalThis, 'confirm').mockReturnValue(true);
    await userEvent.click(screen.getByLabelText(/Injured/));
    expect(confirm).toHaveBeenCalled();

    await userEvent.type(screen.getByLabelText('Place'), 'Gate 2');
    await userEvent.type(screen.getByLabelText('Time'), '2030-01-01T09:00');
    await userEvent.click(publish);
    await waitFor(() => expect(calls.some((c) => c.path === '/api/events/100/callup/publish')).toBe(true));
    const body = calls.find((c) => c.path === '/api/events/100/callup/publish')!.body as Schemas['CallUpRequest'];
    expect(body.players).toHaveLength(12);
    expect(body.players.find((p) => p.playerId === 99)?.override).toBe(true);
    expect(body.meetingPoint).toBe('Gate 2');
    // the form is rebuilt with the new version, but the confirmation stays visible
    expect(await screen.findByText(/Call-up published/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Publish changes' })).toBeInTheDocument();
  });

  it('does not select a not-available player if the coach does not confirm', async () => {
    loginAs();
    server.on('GET', '/api/events/{eventId}/callup', board(boardPlayers(1, 'NO_RESPONSE')));
    renderAt(<CallUpBuilderPage />, { path: '/events/:eventId/callup', route: '/events/100/callup' });
    vi.spyOn(globalThis, 'confirm').mockReturnValue(false);
    const box = await screen.findByLabelText('1. Player 1');
    await userEvent.click(box);
    expect(box).not.toBeChecked();
  });

  it('publishes a line-up with 11 starters and one goalkeeper (UC-11)', async () => {
    loginAs();
    const players = boardPlayers(12).map((p, i) => ({
      ...p, selected: true, lineUpRole: i < 11 ? 'STARTER' as const : 'SUB' as const,
      lineUpPosition: i === 0 ? 'GK' as const : 'MF' as const,
    }));
    server.on('GET', '/api/events/{eventId}/callup', board(players, { status: 'PUBLISHED', meetingPoint: 'Gate', meetingTime: kickOff }));
    server.on('PUT', '/api/events/{eventId}/lineup', board(players, { status: 'LINED_UP' }));
    renderAt(<CallUpBuilderPage />, { path: '/events/:eventId/callup', route: '/events/100/callup' });
    const publish = await screen.findByRole('button', { name: 'Publish line-up' });
    expect(screen.getByText('11/11 starters')).toBeInTheDocument();
    await userEvent.selectOptions(screen.getByLabelText('Position of Player 2'), 'GK');
    expect(publish).toBeDisabled();
    expect(screen.getByText('There must be exactly one starting goalkeeper.')).toBeInTheDocument();
    await userEvent.selectOptions(screen.getByLabelText('Position of Player 2'), 'MF');
    await userEvent.click(publish);
    await waitFor(() => expect(calls.some((c) => c.path === '/api/events/100/lineup')).toBe(true));
  });
});

describe('my call-up (UC-12)', () => {
  it('shows whether my child is called up and the meeting point', async () => {
    loginAs();
    server.on('GET', '/api/events/{eventId}/callup/mine', {
      eventId: 100, published: true, status: 'LINED_UP', meetingPoint: 'Gate 2', meetingTime: kickOff, formation: '4-3-3',
      players: [{ playerId: 7, name: 'Leo Gil', calledUp: true, role: 'STARTER', position: 'GK' }],
    });
    renderAt(<MyCallUpCard eventId={100} />);
    const item = (await screen.findByText('Leo Gil')).closest('li')!;
    expect(within(item).getByText('Starter · Goalkeeper')).toBeInTheDocument();
    expect(screen.getByText(/Meet at Gate 2/)).toBeInTheDocument();
  });

  it('says when the call-up is not published yet', async () => {
    loginAs();
    server.on('GET', '/api/events/{eventId}/callup/mine', {
      eventId: 100, published: false, players: [{ playerId: 7, name: 'Leo Gil', calledUp: false }],
    });
    renderAt(<MyCallUpCard eventId={100} />);
    expect(await screen.findByText('The call-up has not been published yet.')).toBeInTheDocument();
  });
});
