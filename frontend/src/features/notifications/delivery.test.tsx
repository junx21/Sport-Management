import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { DeliveryStatsPage } from './DeliveryStatsPage';
import { NotificationsPage } from './NotificationsPage';
import { calls, server } from '../../test/server';
import { USER, loginAs, renderAt } from '../../test/render';

const REPORT = {
  from: '2026-12-04', to: '2026-12-17', target: 0.99,
  channels: [
    { channel: 'email', delivered: 98, failed: 2, rate: 0.98, meetsTarget: false },
    { channel: 'in-app', delivered: 100, failed: 0, rate: 1, meetsTarget: true },
  ],
  days: [{ day: '2026-12-17', channel: 'email', delivered: 98, failed: 2 }],
};

describe('delivery rate (G5)', () => {
  it('shows the rate per channel against the 99 % target and changes the period', async () => {
    loginAs({ ...USER, roles: ['MANAGER'] });
    server.on('GET', '/api/notifications/delivery-stats', REPORT);
    renderAt(<DeliveryStatsPage />);

    expect(await screen.findByText('98.0 %')).toBeInTheDocument();
    expect(screen.getByText('100.0 %')).toBeInTheDocument();
    expect(screen.getByText('Below the target')).toBeInTheDocument();
    expect(screen.getByText('Meets the target')).toBeInTheDocument();

    await userEvent.click(screen.getByRole('button', { name: 'Last 30 days' }));
    expect(screen.getByRole('button', { name: 'Last 30 days' })).toHaveAttribute('aria-pressed', 'true');
    await waitFor(() => expect(calls.filter((c) => c.path === '/api/notifications/delivery-stats')).toHaveLength(2));
  });

  it('only managers see the link from the alerts page', async () => {
    server.on('GET', '/api/notifications', []);
    loginAs();
    const { unmount } = renderAt(<NotificationsPage />);
    expect(await screen.findByRole('button', { name: 'Mark all as read' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Delivery rate' })).not.toBeInTheDocument();
    unmount();

    loginAs({ ...USER, roles: ['MANAGER'] });
    renderAt(<NotificationsPage />);
    expect(await screen.findByRole('link', { name: 'Delivery rate' })).toBeInTheDocument();
  });
});
