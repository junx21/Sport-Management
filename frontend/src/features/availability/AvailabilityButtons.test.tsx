/**
 * UT-15 (Section 5.1.1): the availability buttons render the API answer. MSW answers the
 * PUT with 200 (the parent may answer) or 403 (the API refuses); the component must show
 * the new state in the first case and the translated error in the second.
 */
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { AvailabilityButtons } from './AvailabilityButtons';
import { calls, json, server } from '../../test/server';
import { USER, loginAs, renderAt } from '../../test/render';

const PARENT = { ...USER, id: 2, roles: ['PARENT' as const] };
const answer = { eventId: 100, playerId: 7, playerName: 'Leo Gil', status: 'NO_RESPONSE' as const, fromAbsence: false };
const PUT = '/api/events/{eventId}/availability/{playerId}';

describe('UT-15 AvailabilityButtons', () => {
  it('200: sends the answer once', async () => {
    loginAs(PARENT);
    server.on('PUT', PUT, ({ body }) => ({ ...answer, ...(body as object) }));
    renderAt(<AvailabilityButtons eventId={100} answer={answer} open />);

    const button = screen.getByRole('button', { name: 'Available' });
    expect(button).toHaveAttribute('aria-pressed', 'false');
    await userEvent.click(button);

    await waitFor(() => expect(calls.filter((c) => c.method === 'PUT')).toHaveLength(1));
    expect(calls.find((c) => c.method === 'PUT')).toMatchObject({
      path: '/api/events/100/availability/7', body: { status: 'AVAILABLE' },
    });
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('shows the answer that comes back as selected', () => {
    loginAs(PARENT);
    renderAt(<AvailabilityButtons eventId={100} answer={{ ...answer, status: 'AVAILABLE' }} open />);
    expect(screen.getByRole('button', { name: 'Available' })).toHaveAttribute('aria-pressed', 'true');
  });

  it('403: shows the translated error and keeps the buttons usable', async () => {
    loginAs(PARENT);
    server.on('PUT', PUT, () => json({ status: 403, code: 'FORBIDDEN', message: 'Forbidden' }, 403));
    renderAt(<AvailabilityButtons eventId={100} answer={answer} open />);

    await userEvent.click(screen.getByRole('button', { name: 'Available' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('You are not allowed to do this.');
    expect(screen.getByRole('button', { name: 'Available' })).toBeEnabled();
  });

  it('closed: no buttons, only the closed message', () => {
    loginAs(PARENT);
    renderAt(<AvailabilityButtons eventId={100} answer={answer} open={false} />);
    expect(screen.queryByRole('button')).not.toBeInTheDocument();
  });
});
