import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { NotificationsPage } from './NotificationsPage';
import { AnnouncementsPage } from './AnnouncementsPage';
import { calls, json, server } from '../../test/server';
import { loginAs, renderAt } from '../../test/render';
import { STAFF } from '../../test/fixtures';

describe('notifications', () => {
  it('opening a notification marks it read and goes to the event (NFR-U1)', async () => {
    loginAs();
    server.on('GET', '/api/notifications', [
      { id: 1, type: 'AVAILABILITY_REMINDER', title: 'Reminder', body: 'Answer', link: 'https://sportivo.app/events/100', createdAt: '2026-12-01T10:00:00Z', read: false },
    ]);
    server.on('POST', '/api/notifications/{id}/read', null);
    renderAt(<NotificationsPage />);
    await userEvent.click(await screen.findByRole('button', { name: /Reminder/ }));
    expect(await screen.findByTestId('location')).toBeInTheDocument();
    expect(calls.some((c) => c.path === '/api/notifications/1/read')).toBe(true);
  });
});

describe('announcements (UC-13)', () => {
  it('the coach posts and pins announcements', async () => {
    loginAs();
    server.on('GET', '/api/teams/{teamId}/staff', STAFF);
    server.on('GET', '/api/teams/{teamId}/announcements', [
      { id: 1, teamId: 10, title: 'Kit', body: 'Blue', pinned: false, authorName: 'Carla', createdAt: '2026-12-01T10:00:00Z' },
    ]);
    server.on('POST', '/api/teams/{teamId}/announcements', () => json({ status: 422, code: 'TOO_MANY_PINNED', message: '' }, 422));
    server.on('PATCH', '/api/announcements/{id}', {});
    renderAt(<AnnouncementsPage />, { path: '/teams/:teamId/announcements', route: '/teams/10/announcements' });
    expect(await screen.findByText('Blue')).toBeInTheDocument();
    await userEvent.type(await screen.findByLabelText('Title'), 'Bus');
    await userEvent.type(screen.getByLabelText('Text'), 'At 9');
    await userEvent.click(screen.getByRole('checkbox'));
    await userEvent.click(screen.getByRole('button', { name: 'Publish' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('At most 3 announcements');
    await userEvent.click(screen.getAllByRole('button', { name: 'Pin' })[0]);
    await waitFor(() => expect(calls.find((c) => c.method === 'PATCH')?.body).toEqual({ pinned: true }));
  });
});
