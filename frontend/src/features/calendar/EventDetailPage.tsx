import { useMemo } from 'react';
import { Link, useParams } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { client, unwrap } from '../../api/client';
import { Card, ErrorAlert, Loading, PageHeader } from '../../components/ui';
import { formatDateTime } from '../../lib/dates';
import { useIsStaff } from '../teams/api';
import { AnswerPanel } from '../availability/AnswerPanel';
import { AvailabilityBoard } from '../availability/AvailabilityBoard';
import { useEventAvailability, useMyAnswers } from '../availability/api';
import { MyCallUpCard } from '../callup/MyCallUpCard';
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

  return (
    <>
      <PageHeader
        title={e.type === 'MATCH' ? `${e.teamName} – ${e.opponent}` : `${t('calendar.training')} · ${e.teamName}`}
        actions={isStaff && !cancelled && (
          <>
            {e.type === 'MATCH' && <Link className="btn btn-primary" to={`/events/${eventId}/callup`}>{t('callup.build')}</Link>}
            <Link className="btn" to={`/events/${eventId}/edit`}>{t('common.edit')}</Link>
            <button type="button" className="btn btn-danger" disabled={cancel.isPending}
              onClick={() => globalThis.confirm(t('event.confirmCancel')) && cancel.mutate()}>
              {t('event.cancel')}
            </button>
          </>
        )}
      />
      {cancelled && <p className="alert alert-error">{t('event.isCancelled')}</p>}
      <ErrorAlert error={cancel.error} />
      <div className="grid-2">
        <Card title={t('event.details')}>
          <dl className="details">
            <dt>{t('event.startsAt')}</dt><dd>{formatDateTime(e.startsAt)}</dd>
            <dt>{t('event.venue')}</dt><dd>{e.venue}</dd>
            {e.type === 'MATCH' && <><dt>{t('event.homeAway')}</dt><dd>{t(`event.${e.homeAway}`)}</dd></>}
            <dt>{t('event.deadline')}</dt><dd>{formatDateTime(e.availabilityDeadline)}</dd>
          </dl>
        </Card>
        {myAnswers.length > 0 && (
          <Card title={t('availability.myAnswer')}>
            {myAnswers.map((a) => <AnswerPanel key={a.playerId} eventId={eventId} answer={a} open={open} />)}
          </Card>
        )}
        {e.type === 'MATCH' && !isStaff && <MyCallUpCard eventId={eventId} />}
        <Card title={t('availability.title')}>
          {availability.data ? <AvailabilityBoard data={availability.data} /> : <Loading />}
          <ErrorAlert error={availability.error} />
        </Card>
      </div>
    </>
  );
}
