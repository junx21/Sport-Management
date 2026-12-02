import { useState, type FormEvent } from 'react';
import { useNavigate, useParams } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { client, unwrap, type Schemas } from '../../api/client';
import { Card, ErrorAlert, Field, Loading, PageHeader } from '../../components/ui';
import { isoToLocalInput, localInputToIso } from '../../lib/dates';
import { useEvent } from './api';

interface FormState {
  type: Schemas['EventType'];
  startsAt: string;
  endsAt: string;
  venue: string;
  deadline: string;
  opponent: string;
  homeAway: Schemas['HomeAway'];
  repeatWeeks: number;
}

const EMPTY: FormState = {
  type: 'MATCH', startsAt: '', endsAt: '', venue: '', deadline: '', opponent: '', homeAway: 'HOME', repeatWeeks: 1,
};

/** UC-05 Create or edit an event (create: /teams/:teamId/events/new, edit: /events/:eventId/edit). */
export function EventFormPage() {
  const { teamId, eventId } = useParams();
  const editing = eventId !== undefined;
  const existing = useEvent(Number(eventId ?? 0), editing);
  if (editing && existing.isLoading) return <Loading />;
  if (editing && !existing.data) return <ErrorAlert error={existing.error} />;
  const e = existing.data;
  const initial: FormState = editing && e ? {
    type: e.type, startsAt: isoToLocalInput(e.startsAt), endsAt: isoToLocalInput(e.endsAt), venue: e.venue,
    deadline: isoToLocalInput(e.availabilityDeadline), opponent: e.opponent ?? '', homeAway: e.homeAway ?? 'HOME',
    repeatWeeks: 1,
  } : EMPTY;
  return <EventForm teamId={teamId} eventId={eventId} initial={initial} />;
}

function EventForm({ teamId, eventId, initial }: { teamId?: string; eventId?: string; initial: FormState }) {
  const editing = eventId !== undefined;
  const { t } = useTranslation();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [form, setForm] = useState<FormState>(initial);

  const save = useMutation({
    mutationFn: async () => {
      const body: Schemas['EventRequest'] = {
        type: form.type,
        startsAt: localInputToIso(form.startsAt),
        endsAt: localInputToIso(form.endsAt),
        venue: form.venue,
        availabilityDeadline: form.deadline ? localInputToIso(form.deadline) : undefined,
        opponent: form.type === 'MATCH' ? form.opponent : undefined,
        homeAway: form.type === 'MATCH' ? form.homeAway : undefined,
        repeatWeeks: !editing && form.type === 'TRAINING' && form.repeatWeeks > 1 ? form.repeatWeeks : undefined,
      };
      if (editing) {
        const updated = await unwrap(client.PUT('/api/events/{eventId}', { params: { path: { eventId: Number(eventId) } }, body }));
        return updated.id;
      }
      const created = await unwrap(client.POST('/api/teams/{teamId}/events', { params: { path: { teamId: Number(teamId) } }, body }));
      return created[0].id;
    },
    onSuccess: async (id) => {
      await queryClient.invalidateQueries({ queryKey: ['events'] });
      await queryClient.invalidateQueries({ queryKey: ['event', id] });
      navigate(`/events/${id}`);
    },
  });

  const set = <K extends keyof FormState>(key: K, value: FormState[K]) => setForm((f) => ({ ...f, [key]: value }));

  function submit(e: FormEvent) {
    e.preventDefault();
    save.mutate();
  }

  return (
    <>
      <PageHeader title={editing ? t('event.editTitle') : t('event.newTitle')} />
      <Card>
        <form className="form form-grid" onSubmit={submit}>
          <Field label={t('event.type')}>
            <select value={form.type} disabled={editing} onChange={(e) => set('type', e.target.value as FormState['type'])}>
              <option value="MATCH">{t('calendar.types.MATCH')}</option>
              <option value="TRAINING">{t('calendar.types.TRAINING')}</option>
            </select>
          </Field>
          {form.type === 'MATCH' && (
            <>
              <Field label={t('event.opponent')}>
                <input required maxLength={100} value={form.opponent} onChange={(e) => set('opponent', e.target.value)} />
              </Field>
              <Field label={t('event.homeAway')}>
                <select value={form.homeAway} onChange={(e) => set('homeAway', e.target.value as FormState['homeAway'])}>
                  <option value="HOME">{t('event.HOME')}</option>
                  <option value="AWAY">{t('event.AWAY')}</option>
                </select>
              </Field>
            </>
          )}
          <Field label={t('event.startsAt')}>
            <input type="datetime-local" required value={form.startsAt} onChange={(e) => set('startsAt', e.target.value)} />
          </Field>
          <Field label={t('event.endsAt')}>
            <input type="datetime-local" required value={form.endsAt} onChange={(e) => set('endsAt', e.target.value)} />
          </Field>
          <Field label={t('event.venue')}>
            <input required maxLength={150} value={form.venue} onChange={(e) => set('venue', e.target.value)} />
          </Field>
          <Field label={t('event.deadline')} hint={t('event.deadlineHint')}>
            <input type="datetime-local" value={form.deadline} onChange={(e) => set('deadline', e.target.value)} />
          </Field>
          {!editing && form.type === 'TRAINING' && (
            <Field label={t('event.repeatWeeks')} hint={t('event.repeatHint')}>
              <input type="number" min={1} max={52} value={form.repeatWeeks}
                onChange={(e) => set('repeatWeeks', Number(e.target.value))} />
            </Field>
          )}
          <ErrorAlert error={save.error} />
          <div className="actions">
            <button type="submit" className="btn btn-primary" disabled={save.isPending}>{t('common.save')}</button>
            <button type="button" className="btn" onClick={() => navigate(-1)}>{t('common.cancel')}</button>
          </div>
        </form>
      </Card>
    </>
  );
}
