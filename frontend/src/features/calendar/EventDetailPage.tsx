import { useMemo } from 'react';
import { Link, useParams } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { client, unwrap } from '../../api/client';
import { Card, ErrorAlert, Loading } from '../../components/ui';
import { Icon } from '../../components/Icon';
import { formatDateTime } from '../../lib/dates';
import { useIsStaff } from '../teams/api';
import { AvailabilityButtons } from '../availability/AvailabilityButtons';
import { AvailabilityBoard } from '../availability/AvailabilityBoard';
import { useEventAvailability, useMyAnswers } from '../availability/api';
import { MyCallUpCard } from '../callup/MyCallUpCard';
import { ResultForm } from '../matches/ResultForm';
import { hasResult, outcomeOf } from '../matches/stats';
import { useEvent } from './api';

/** Event detail: answer availability (UC-08), live count for the coach and my call-up (UC-12). */
export function EventDetailPage() {
  const eventId = Number(useParams().eventId);
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const event = useEvent(eventId);
  const isStaff = useIsStaff(event.data?.teamId);
  const availability = useEventAvailability(eventId, isStaff);
  const range = useMemo(() => {
    if (!event.data) return null;
    const start = new Date(event.data.startsAt);
    return { from: new Date(start.getTime() - 60_000), to: new Date(start.getTime() + 60_000) };
  }, [event.data]);
  const mine = useMyAnswers(range?.from ?? new Date(0), range?.to ?? new Date(0));
  const myAnswers = (range ? mine.data ?? [] : []).filter((a) => a.eventId === eventId);
  const cancel = useMutation({
    mutationFn: () => unwrap(client.POST('/api/events/{eventId}/cancel', { params: { path: { eventId } } })),
    onSuccess: () => queryClient.invalidateQueries(),
  });

  if (event.isLoading) return <Loading />;
  if (!event.data) return <ErrorAlert error={event.error} />;
  const e = event.data;
  const cancelled = e.status === 'CANCELLED';
  const open = !cancelled && new Date(e.availabilityDeadline) > new Date();
  const played = e.type === 'MATCH' && !cancelled && new Date(e.startsAt) <= new Date();
  const outcome = outcomeOf(e);

  return (
    <>
      <section className={`event-hero hero-${e.type.toLowerCase()}${cancelled ? ' hero-cancelled' : ''}`}>
        <div className="hero-text">
          <span className="hero-kicker">{t(`calendar.types.${e.type}`)} · {e.teamName}</span>
          <h1>{e.type === 'MATCH' ? `${e.teamName} – ${e.opponent}` : `${t('calendar.training')} · ${e.teamName}`}</h1>
          {hasResult(e) && outcome && (
            <p className="hero-score">
              <strong>{e.goalsFor} – {e.goalsAgainst}</strong>
              <span>{t(`matches.outcomes.${outcome}`)}</span>
            </p>
          )}
          <div className="hero-meta">
            <span><Icon name="clock" size={16} /> {formatDateTime(e.startsAt)}</span>
            <span><Icon name="pin" size={16} /> {e.venue}</span>
            {e.type === 'MATCH' && <span><Icon name="ball" size={16} /> {t(`event.${e.homeAway}`)}</span>}
          </div>
        </div>
        {isStaff && !cancelled && (
          <div className="hero-actions">
            {e.type === 'MATCH' && (
              <Link className="btn btn-light" to={`/events/${eventId}/callup`}>
                <Icon name="clipboard" size={18} />{t('callup.build')}
              </Link>
            )}
            <Link className="btn btn-glass" to={`/events/${eventId}/edit`}>
              <Icon name="edit" size={18} />{t('common.edit')}
            </Link>
            <button type="button" className="btn btn-glass" disabled={cancel.isPending}
              onClick={() => globalThis.confirm(t('event.confirmCancel')) && cancel.mutate()}>
              <Icon name="x" size={18} />{t('event.cancel')}
            </button>
          </div>
        )}
      </section>
      {cancelled && <p className="alert alert-error">{t('event.isCancelled')}</p>}
      <ErrorAlert error={cancel.error} />
      <div className="layout-split">
        <div className="stack">
          {myAnswers.length > 0 && (
            <Card title={t('availability.myAnswer')}>
              {myAnswers.map((a) => <AvailabilityButtons key={a.playerId} eventId={eventId} answer={a} open={open} />)}
            </Card>
          )}
          {e.type === 'MATCH' && !isStaff && <MyCallUpCard eventId={eventId} />}
          <Card title={t('availability.title')}>
            {availability.data ? <AvailabilityBoard data={availability.data} /> : <Loading />}
            <ErrorAlert error={availability.error} />
          </Card>
        </div>
        <div className="stack">
          <Card title={t('event.details')}>
            <dl className="details">
              <dt>{t('event.startsAt')}</dt><dd>{formatDateTime(e.startsAt)}</dd>
              <dt>{t('event.venue')}</dt><dd>{e.venue}</dd>
              {e.type === 'MATCH' && <><dt>{t('event.homeAway')}</dt><dd>{t(`event.${e.homeAway}`)}</dd></>}
              <dt>{t('event.deadline')}</dt><dd>{formatDateTime(e.availabilityDeadline)}</dd>
            </dl>
          </Card>
          {played && isStaff && (
            <Card title={t('matches.result')}>
              <ResultForm key={`${e.goalsFor}-${e.goalsAgainst}`} event={e} />
            </Card>
          )}
        </div>
      </div>
    </>
  );
}
