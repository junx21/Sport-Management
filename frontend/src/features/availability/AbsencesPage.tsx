import { useState, type FormEvent } from 'react';
import { useTranslation } from 'react-i18next';
import { useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query';
import { client, unwrap, type Schemas } from '../../api/client';
import { Card, EmptyState, ErrorAlert, Field, Loading, PageHeader } from '../../components/ui';
import { useAuth } from '../../auth/AuthContext';

const CATEGORIES: Schemas['AbsenceCategory'][] = ['INJURY', 'ILLNESS', 'HOLIDAY', 'SCHOOL_TRIP', 'OTHER'];

/** UC-09 Register a date-range absence for myself or my children. */
export function AbsencesPage() {
  const { t } = useTranslation();
  const { user } = useAuth();
  const queryClient = useQueryClient();
  const myPlayers = useQuery({ queryKey: ['me', 'players'], queryFn: () => unwrap(client.GET('/api/me/players')) });
  const players = new Map<number, string>((myPlayers.data ?? []).map((p) => [p.playerId, p.name]));
  const ids = [...players.keys()];

  const lists = useQueries({
    queries: ids.map((playerId) => ({
      queryKey: ['absences', playerId],
      queryFn: () => unwrap(client.GET('/api/players/{playerId}/absences', { params: { path: { playerId } } })),
    })),
  });
  const [form, setForm] = useState<{ playerId: number; startDate: string; endDate: string; category: Schemas['AbsenceCategory']; note: string }>(
    { playerId: 0, startDate: '', endDate: '', category: 'INJURY', note: '' },
  );
  const register = useMutation({
    mutationFn: () => unwrap(client.POST('/api/players/{playerId}/absences', {
      params: { path: { playerId: form.playerId || ids[0] } },
      body: { startDate: form.startDate, endDate: form.endDate, category: form.category, note: form.note || undefined },
    })),
    onSuccess: () => {
      setForm({ ...form, startDate: '', endDate: '', note: '' });
      return queryClient.invalidateQueries();
    },
  });
  const cancel = useMutation({
    mutationFn: (absenceId: number) => unwrap(client.DELETE('/api/absences/{absenceId}', { params: { path: { absenceId } } })),
    onSuccess: () => queryClient.invalidateQueries(),
  });

  function submit(e: FormEvent) {
    e.preventDefault();
    register.mutate();
  }

  if (myPlayers.isLoading) return <Loading />;
  const absences = lists.flatMap((q) => q.data ?? []);

  return (
    <>
      <PageHeader title={t('absences.title')} />
      {ids.length === 0 ? (
        <Card><EmptyState text={t('absences.noPlayers', { name: user?.fullName })} /></Card>
      ) : (
        <div className="grid-2">
          <Card title={t('absences.register')}>
            <form className="form" onSubmit={submit}>
              {ids.length > 1 && (
                <Field label={t('absences.player')}>
                  <select value={form.playerId || ids[0]} onChange={(e) => setForm({ ...form, playerId: Number(e.target.value) })}>
                    {ids.map((id) => <option key={id} value={id}>{players.get(id)}</option>)}
                  </select>
                </Field>
              )}
              <Field label={t('absences.from')}><input type="date" required value={form.startDate} onChange={(e) => setForm({ ...form, startDate: e.target.value })} /></Field>
              <Field label={t('absences.to')}><input type="date" required min={form.startDate} value={form.endDate} onChange={(e) => setForm({ ...form, endDate: e.target.value })} /></Field>
              <Field label={t('absences.category')}>
                <select value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value as Schemas['AbsenceCategory'] })}>
                  {CATEGORIES.map((c) => <option key={c} value={c}>{t(`absences.categories.${c}`)}</option>)}
                </select>
              </Field>
              <Field label={t('availability.note')} hint={t('availability.medicalPrivacy')}>
                <input maxLength={500} value={form.note} onChange={(e) => setForm({ ...form, note: e.target.value })} />
              </Field>
              <p className="muted small">{t('absences.help')}</p>
              <ErrorAlert error={register.error} />
              <button className="btn btn-primary" disabled={register.isPending}>{t('absences.registerButton')}</button>
            </form>
          </Card>
          <Card title={t('absences.list')}>
            {absences.length === 0 && <EmptyState text={t('absences.none')} />}
            <ul className="player-list">
              {absences.map((a) => (
                <li key={a.id}>
                  <span>{a.playerName}: {a.startDate} → {a.endDate} · {t(`absences.categories.${a.category}`)}</span>
                  <button type="button" className="btn btn-ghost" onClick={() => cancel.mutate(a.id)}>{t('absences.cancel')}</button>
                </li>
              ))}
            </ul>
            <ErrorAlert error={cancel.error} />
          </Card>
        </div>
      )}
    </>
  );
}
