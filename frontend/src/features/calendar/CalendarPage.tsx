import { useMemo, useState } from 'react';
import { Link } from 'react-router';
import { useTranslation } from 'react-i18next';
import type { Schemas } from '../../api/client';
import { Card, EmptyState, ErrorAlert, Loading, PageHeader } from '../../components/ui';
import { dayKey, formatDayParts, formatMonth, formatTime, monthGrid, weekdayNames } from '../../lib/dates';
import { Icon } from '../../components/Icon';
import { useMyTeams, useIsStaff } from '../teams/api';
import { useCalendar } from './api';

type EventView = Schemas['EventView'];

/** UC-07 View calendar: month and list view of the user's teams. */
export function CalendarPage() {
  const { t } = useTranslation();
  const [month, setMonth] = useState(() => new Date(new Date().getFullYear(), new Date().getMonth(), 1));
  const [view, setView] = useState<'month' | 'list'>(() => (window.innerWidth < 640 ? 'list' : 'month'));
  const [teamId, setTeamId] = useState<number | undefined>();
  const teams = useMyTeams();
  const grid = useMemo(() => monthGrid(month), [month]);
  const weeks = useMemo(() => Array.from({ length: grid.length / 7 }, (_, i) => grid.slice(i * 7, i * 7 + 7)), [grid]);
  const from = view === 'month' ? grid[0] : month;
  const to = view === 'month'
    ? new Date(grid[41].getFullYear(), grid[41].getMonth(), grid[41].getDate() + 1)
    : new Date(month.getFullYear(), month.getMonth() + 1, 1);
  const events = useCalendar(from, to, teamId);
  const selectedTeam = teamId ?? (teams.data?.length === 1 ? teams.data[0].id : undefined);
  const isStaff = useIsStaff(selectedTeam);

  const shift = (n: number) => setMonth(new Date(month.getFullYear(), month.getMonth() + n, 1));
  const byDay = useMemo(() => {
    const map = new Map<string, EventView[]>();
    for (const e of events.data ?? []) {
      const key = dayKey(e.startsAt);
      map.set(key, [...(map.get(key) ?? []), e]);
    }
    return map;
  }, [events.data]);

  return (
    <>
      <PageHeader
        title={t('calendar.title')}
        actions={isStaff && selectedTeam !== undefined && (
          <>
            <Link className="btn btn-primary" to={`/teams/${selectedTeam}/events/new`}>
              <Icon name="plus" size={18} />{t('calendar.newEvent')}
            </Link>
            <Link className="btn" to={`/teams/${selectedTeam}/import`}>
              <Icon name="upload" size={18} />{t('calendar.import')}
            </Link>
          </>
        )}
      />
      <div className="toolbar">
        <div className="month-switch">
          <button type="button" className="btn btn-icon" onClick={() => shift(-1)} aria-label={t('calendar.previous')}>
            <Icon name="chevronLeft" />
          </button>
          <h2 className="month-title">{formatMonth(month)}</h2>
          <button type="button" className="btn btn-icon" onClick={() => shift(1)} aria-label={t('calendar.next')}>
            <Icon name="chevronRight" />
          </button>
        </div>
        {(teams.data?.length ?? 0) > 1 && (
          <select aria-label={t('calendar.team')} value={teamId ?? ''}
            onChange={(e) => setTeamId(e.target.value ? Number(e.target.value) : undefined)}>
            <option value="">{t('calendar.allTeams')}</option>
            {teams.data!.map((team) => <option key={team.id} value={team.id}>{team.name}</option>)}
          </select>
        )}
        <div className="segmented" role="group" aria-label={t('calendar.view')}>
          <button type="button" aria-pressed={view === 'month'} onClick={() => setView('month')}>{t('calendar.month')}</button>
          <button type="button" aria-pressed={view === 'list'} onClick={() => setView('list')}>{t('calendar.list')}</button>
        </div>
      </div>
      {events.isLoading && <Loading />}
      <ErrorAlert error={events.error} />
      {teams.data?.length === 0 && (
        <Card><EmptyState text={t('calendar.noTeams')} /><Link to="/teams">{t('nav.teams')}</Link></Card>
      )}
      {events.data && view === 'list' && <EventList events={events.data} />}
      {events.data && view === 'month' && (
        <div className="month-grid" role="grid" aria-label={formatMonth(month)}>
          {/* WCAG 2.1 (NFR-U2): cells inside rows; .month-row uses display: contents, so the layout does not change */}
          <div role="row" className="month-row">
            {weekdayNames().map((name) => <div key={name} role="columnheader" className="weekday">{name}</div>)}
          </div>
          {weeks.map((week) => (
            <div key={dayKey(week[0])} role="row" className="month-row">
              {week.map((day) => {
                const key = dayKey(day);
                const dayEvents = byDay.get(key) ?? [];
                const other = day.getMonth() !== month.getMonth();
                return (
                  <div key={key} role="gridcell" className={`day${other ? ' day-other' : ''}${key === dayKey(new Date()) ? ' day-today' : ''}`}>
                    <span className="day-number">{day.getDate()}</span>
                    {dayEvents.map((e) => (
                      <Link key={e.id} to={`/events/${e.id}`} title={e.teamName}
                        className={`chip chip-${e.type.toLowerCase()}${e.status === 'CANCELLED' ? ' chip-cancelled' : ''}`}>
                        {formatTime(e.startsAt)} {e.type === 'MATCH' ? e.opponent : t('calendar.training')}
                      </Link>
                    ))}
                  </div>
                );
              })}
            </div>
          ))}
        </div>
      )}
    </>
  );
}

/** Big day number with weekday and month, like a calendar page. */
export function DateBlock({ iso }: { iso: string }) {
  const { weekday, day, month } = formatDayParts(iso);
  return (
    <span className="date-block" aria-hidden="true">
      <span className="date-weekday">{weekday}</span>
      <span className="date-day">{day}</span>
      <span className="date-month">{month}</span>
    </span>
  );
}

export function EventList({ events }: { events: EventView[] }) {
  const { t } = useTranslation();
  if (events.length === 0) return <EmptyState text={t('calendar.noEvents')} />;
  return (
    <ul className="event-list">
      {events.map((e) => (
        <li key={e.id} className={e.status === 'CANCELLED' ? 'cancelled' : ''}>
          <Link to={`/events/${e.id}`} className={`event-row event-${e.type.toLowerCase()}`}>
            <DateBlock iso={e.startsAt} />
            <span className="event-main">
              <span className={`event-type type-${e.type.toLowerCase()}`}>{t(`calendar.types.${e.type}`)}</span>
              <strong>{e.type === 'MATCH' ? `${e.teamName} – ${e.opponent}` : e.teamName}</strong>
              <span className="event-meta">
                <span><Icon name="clock" size={15} /> {formatTime(e.startsAt)}</span>
                <span><Icon name="pin" size={15} /> {e.venue}</span>
              </span>
            </span>
            {e.goalsFor !== undefined && e.status !== 'CANCELLED' && (
              <strong className="event-score">{e.goalsFor} – {e.goalsAgainst}</strong>
            )}
            {e.status === 'CANCELLED'
              ? <span className="badge badge-cancelled">{t('calendar.cancelled')}</span>
              : <Icon name="chevronRight" className="event-chevron" />}
          </Link>
        </li>
      ))}
    </ul>
  );
}
