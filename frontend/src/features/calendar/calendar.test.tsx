import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { CalendarPage } from './CalendarPage';
import { EventFormPage } from './EventFormPage';
import { ImportFixturesPage } from './ImportFixturesPage';
import { calls, server } from '../../test/server';
import { loginAs, renderAt } from '../../test/render';
import { MATCH, STAFF, TEAM } from '../../test/fixtures';

describe('calendar (UC-07)', () => {
  it('lists the events and marks cancelled ones', async () => {
    loginAs();
    server.on('GET', '/api/teams/mine', [TEAM]);
    server.on('GET', '/api/teams/{teamId}/staff', STAFF);
    server.on('GET', '/api/events', [MATCH, { ...MATCH, id: 101, status: 'CANCELLED', opponent: 'AD Otro' }]);
    renderAt(<CalendarPage />);
    await userEvent.click(screen.getByRole('button', { name: 'List' }));
    expect(await screen.findByText('Infantil A – CF Rival')).toBeInTheDocument();
    expect(screen.getAllByText('Cancelled')).toHaveLength(1);
    expect(screen.getByRole('link', { name: 'New event' })).toHaveAttribute('href', '/teams/10/events/new');
  });

  it('shows the month grid and moves between months', async () => {
    loginAs();
    server.on('GET', '/api/teams/mine', [TEAM]);
    server.on('GET', '/api/teams/{teamId}/staff', []);
    server.on('GET', '/api/events', [MATCH]);
    renderAt(<CalendarPage />);
    await userEvent.click(screen.getByRole('button', { name: 'Month' }));
    expect(await screen.findAllByRole('gridcell')).toHaveLength(42);
    const before = calls.filter((c) => c.path === '/api/events').length;
    await userEvent.click(screen.getByRole('button', { name: 'Next month' }));
    await waitFor(() => expect(calls.filter((c) => c.path === '/api/events').length).toBeGreaterThan(before));
    expect(screen.queryByRole('link', { name: 'New event' })).not.toBeInTheDocument();
  });
});

describe('event form (UC-05)', () => {
  it('creates a weekly training', async () => {
    loginAs();
    server.on('POST', '/api/teams/{teamId}/events', [{ ...MATCH, id: 7, type: 'TRAINING' }]);
    renderAt(<EventFormPage />, { path: '/teams/:teamId/events/new', route: '/teams/10/events/new' });
    await userEvent.selectOptions(screen.getByLabelText('Type'), 'TRAINING');
    await userEvent.type(screen.getByLabelText('Start'), '2030-01-07T18:00');
    await userEvent.type(screen.getByLabelText('End'), '2030-01-07T19:30');
    await userEvent.type(screen.getByLabelText('Venue'), 'Pista');
    await userEvent.clear(screen.getByLabelText('Repeat for weeks'));
    await userEvent.type(screen.getByLabelText('Repeat for weeks'), '4');
    await userEvent.click(screen.getByRole('button', { name: 'Save' }));
    await waitFor(() => expect(calls.find((c) => c.method === 'POST')?.body).toMatchObject({
      type: 'TRAINING', venue: 'Pista', repeatWeeks: 4,
    }));
    expect(await screen.findByTestId('location')).toBeInTheDocument();
  });

  it('edits an existing match', async () => {
    loginAs();
    server.on('GET', '/api/events/{eventId}', MATCH);
    server.on('PUT', '/api/events/{eventId}', MATCH);
    renderAt(<EventFormPage />, { path: '/events/:eventId/edit', route: '/events/100/edit' });
    const venue = await screen.findByLabelText('Venue');
    expect(venue).toHaveValue('Campo Norte');
    await userEvent.clear(venue);
    await userEvent.type(venue, 'Otro campo');
    await userEvent.click(screen.getByRole('button', { name: 'Save' }));
    await waitFor(() => expect(calls.find((c) => c.method === 'PUT')?.body).toMatchObject({
      venue: 'Otro campo', opponent: 'CF Rival', homeAway: 'HOME',
    }));
  });
});

describe('CSV import (UC-06)', () => {
  it('shows the preview and imports only the valid rows', async () => {
    loginAs();
    server.on('POST', '/api/teams/{teamId}/fixtures/preview', {
      validRows: 1, invalidRows: 1,
      rows: [
        { line: 2, date: '2030-01-01', time: '10:00', opponent: 'A', venue: 'C', homeAway: 'HOME', errors: [] },
        { line: 3, errors: ['Invalid date'] },
      ],
    });
    server.on('POST', '/api/teams/{teamId}/fixtures/import', { imported: 1, skipped: 1 });
    renderAt(<ImportFixturesPage />, { path: '/teams/:teamId/import', route: '/teams/10/import' });
    const file = new File(['date,time,opponent,venue,home_away\n'], 'f.csv', { type: 'text/csv' });
    await userEvent.upload(screen.getByLabelText('CSV file'), file);
    expect(await screen.findByText('1 valid rows and 1 with errors.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Import all' })).toBeDisabled();
    await userEvent.click(screen.getByRole('button', { name: 'Import only the 1 valid rows' }));
    await waitFor(() => expect(calls.some((c) => c.path === '/api/teams/10/fixtures/import')).toBe(true));
  });

  it('rejects files larger than 1 MB without uploading them', async () => {
    loginAs();
    renderAt(<ImportFixturesPage />, { path: '/teams/:teamId/import', route: '/teams/10/import' });
    const big = new File(['x'.repeat(1024 * 1024 + 1)], 'big.csv', { type: 'text/csv' });
    await userEvent.upload(screen.getByLabelText('CSV file'), big);
    expect(screen.getByRole('alert')).toHaveTextContent('larger than 1 MB');
    expect(calls).toHaveLength(0);
  });
});
