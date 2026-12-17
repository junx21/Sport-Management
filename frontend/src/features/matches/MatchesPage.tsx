import { useMemo, useState } from 'react';
import { Link } from 'react-router';
import { useTranslation } from 'react-i18next';
import type { Schemas } from '../../api/client';
import { Card, EmptyState, ErrorAlert, Loading, PageHeader, Stat, TeamSelect } from '../../components/ui';
import { Icon } from '../../components/Icon';
import { formatDateTime, formatDayParts, formatTime } from '../../lib/dates';
import { useCalendar } from '../calendar/api';
import { useEventAvailability } from '../availability/api';
import { useIsStaff, useMyTeams } from '../teams/api';
import { ResultForm } from './ResultForm';
import { outcomeOf, seasonRange, seasonStats, type Outcome } from './stats';

type EventView = Schemas['EventView'];

/** Matches of a team: what is coming, the results and the summary of the season. */
export function MatchesPage() {
  const { t } = useTranslation();
  const teams = useMyTeams();
  const [chosen, setChosen] = useState<number | undefined>();
  const team = teams.data?.find((x) => x.id === chosen) ?? teams.data?.[0];
  const range = useMemo(() => seasonRange(team), [team]);
  const events = useCalendar(range.from, range.to, team?.id);
  const isStaff = useIsStaff(team?.id);
  const stats = useMemo(() => seasonStats(team ? events.data ?? [] : []), [events.data, team]);
  const next = stats.upcoming[0];

  if (teams.isLoading) return <Loading />;
  if (!team) {
    return (
      <>
        <PageHeader title={t('matches.title')} />
        <ErrorAlert error={teams.error} />
        <Card><EmptyState text={t('teams.none')} /></Card>
      </>
    );
  }

  return (
    <>
      <PageHeader
        title={t('matches.title')}
        subtitle={`${team.name} · ${t('matches.season', { season: team.seasonLabel })}`}
        actions={<>
          <TeamSelect teams={teams.data ?? []} value={team.id} onChange={setChosen} label={t('calendar.team')} />
          {isStaff && (
            <Link className="btn btn-primary" to={`/teams/${team.id}/events/new`}>
              <Icon name="plus" size={18} />{t('calendar.newEvent')}
            </Link>
          )}
        </>}
      />
      <ErrorAlert error={events.error} />
      {events.isLoading ? <Loading /> : (
        <>
          <section className="summary" aria-label={t('matches.summary')}>
            <dl className="stat-row">
              <Stat label={t('matches.played')} value={stats.played} />
              <Stat label={t('matches.won')} value={stats.won} tone="ok" />
              <Stat label={t('matches.drawn')} value={stats.drawn} tone="warn" />
              <Stat label={t('matches.lost')} value={stats.lost} tone="danger" />
              <Stat label={t('matches.goals')} value={`${stats.goalsFor} : ${stats.goalsAgainst}`}
                hint={t('matches.goalsHint')} />
            </dl>
            <div className="form-strip">
              <span className="form-strip-label">{t('matches.form')}</span>
              {stats.form.length === 0
                ? <span className="muted small">{t('matches.noForm')}</span>
                : stats.form.map((o, i) => <OutcomeMark key={i} outcome={o} />)}
            </div>
          </section>

          <div className="layout-split even">
            <div className="stack">
              {next && <NextMatch event={next} staff={isStaff} />}
              <Card title={t('matches.upcoming')}>
                {stats.upcoming.length === 0 && <EmptyState text={t('matches.noUpcoming')} />}
                <ul className="match-list">
                  {stats.upcoming.slice(next ? 1 : 0).map((e) => <MatchRow key={e.id} event={e} staff={false} />)}
                </ul>
              </Card>
            </div>
            <Card title={t('matches.results')}>
              {isStaff && stats.withoutResult > 0 && (
                <p className="alert alert-info">{t('matches.missing', { count: stats.withoutResult })}</p>
              )}
              {stats.results.length === 0 && <EmptyState text={t('matches.noResults')} />}
              <ul className="match-list">
                {stats.results.map((e) => <MatchRow key={e.id} event={e} staff={isStaff} />)}
              </ul>
            </Card>
          </div>
        </>
      )}
    </>
  );
}

function OutcomeMark({ outcome }: { outcome: Outcome }) {
  const { t } = useTranslation();
  return (
    <span className={`outcome outcome-${outcome.toLowerCase()}`} title={t(`matches.outcomes.${outcome}`)}>
      {t(`matches.outcomeShort.${outcome}`)}
      <span className="sr-only">{t(`matches.outcomes.${outcome}`)}</span>
    </span>
  );
}

/** The next match, with the live availability of the squad for the coach. */
function NextMatch({ event, staff }: { event: EventView; staff: boolean }) {
  const { t } = useTranslation();
  return (
    <section className="next-match">
      <h2>{t('matches.next')}</h2>
      <p className="next-match-title">{event.teamName} <span aria-hidden="true">–</span> {event.opponent}</p>
      <p className="next-match-meta">
        <span><Icon name="clock" size={16} /> {formatDateTime(event.startsAt)}</span>
        <span><Icon name="pin" size={16} /> {event.venue}</span>
        <span><Icon name="ball" size={16} /> {t(`event.${event.homeAway}`)}</span>
      </p>
      {staff && <SquadCount eventId={event.id} />}
      <div className="actions">
        <Link className="btn btn-light" to={`/events/${event.id}`}>{t('matches.open')}</Link>
        {staff && (
          <Link className="btn btn-glass" to={`/events/${event.id}/callup`}>
            <Icon name="clipboard" size={18} />{t('callup.build')}
          </Link>
        )}
      </div>
    </section>
  );
}

function SquadCount({ eventId }: { eventId: number }) {
  const { t } = useTranslation();
  const availability = useEventAvailability(eventId);
  const c = availability.data?.counts;
  if (!c) return null;
  return (
    <p className="next-match-counts">
      <span>{t('availability.counts.available', { count: c.available })}</span>
      <span>{t('availability.counts.doubtful', { count: c.doubtful })}</span>
      <span>{t('availability.counts.notAvailable', { count: c.notAvailable })}</span>
      <span>{t('availability.counts.noResponse', { count: c.noResponse })}</span>
    </p>
  );
}

function MatchRow({ event, staff }: { event: EventView; staff: boolean }) {
  const { t } = useTranslation();
  const [editing, setEditing] = useState(false);
  const outcome = outcomeOf(event);
  const { weekday, day, month } = formatDayParts(event.startsAt);
  const played = new Date(event.startsAt) <= new Date();
  return (
    <li className="match-row">
      <span className="match-date">
        <span>{weekday} {day} {month}</span>
        <span className="muted">{formatTime(event.startsAt)}</span>
      </span>
      <Link to={`/events/${event.id}`} className="match-name">
        <strong>{event.opponent}</strong>
        <span className="muted small">{t(`event.${event.homeAway}`)} · {event.venue}</span>
      </Link>
      {played && !editing && (
        <span className="match-score">
          {outcome
            ? <><OutcomeMark outcome={outcome} /><strong>{event.goalsFor} – {event.goalsAgainst}</strong></>
            : <span className="muted small">{t('matches.noResult')}</span>}
          {staff && (
            <button type="button" className="btn btn-sm" onClick={() => setEditing(true)}>
              {outcome ? t('common.edit') : t('matches.addResult')}
            </button>
          )}
        </span>
      )}
      {editing && <ResultForm event={event} onDone={() => setEditing(false)} />}
    </li>
  );
}
