import { useState, type FormEvent } from 'react';
import { useTranslation } from 'react-i18next';
import { useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query';
import { client, unwrap, type Schemas } from '../../api/client';
import { Card, EmptyState, ErrorAlert, Field, Loading, PageHeader, TeamSelect } from '../../components/ui';
import { Icon } from '../../components/Icon';
import { useAuth } from '../../auth/AuthContext';
import { dayKey, formatShortDate } from '../../lib/dates';
import { useMyTeams, useSquad, useStaffTeams } from '../teams/api';

type Absence = Schemas['AbsenceView'];
type Category = Schemas['AbsenceCategory'];

const CATEGORIES: Category[] = ['INJURY', 'ILLNESS', 'HOLIDAY', 'SCHOOL_TRIP', 'OTHER'];
const EMPTY = { id: 0, playerId: 0, startDate: '', endDate: '', category: 'INJURY' as Category, note: '' };

/**
 * UC-09 Date-range absences. Players and families register and correct their own; the coach
 * sees the absences of the whole squad and can also register one for a player.
 */
export function AbsencesPage() {
  const { t } = useTranslation();
  const { user, hasRole } = useAuth();
  const queryClient = useQueryClient();
  const teams = useMyTeams();
  const staffTeams = useStaffTeams();
  const [chosenTeam, setChosenTeam] = useState<number | undefined>();
  const team = staffTeams.find((x) => x.id === chosenTeam) ?? staffTeams[0];
  const squad = useSquad(team?.id);
  const myPlayers = useQuery({ queryKey: ['me', 'players'], queryFn: () => unwrap(client.GET('/api/me/players')) });
  const mine = myPlayers.data ?? [];
  const ownLists = useQueries({
    queries: mine.map((p) => ({
      queryKey: ['absences', p.playerId],
      queryFn: () => unwrap(client.GET('/api/players/{playerId}/absences', { params: { path: { playerId: p.playerId } } })),
    })),
  });
  const teamAbsences = useQuery({
    queryKey: ['absences', 'team', team?.id],
    enabled: !!team,
    queryFn: () => unwrap(client.GET('/api/teams/{teamId}/absences', { params: { path: { teamId: team!.id } } })),
  });

  // players the user can register an absence for: their own first, then the squad of the coach
  const options = new Map<number, string>(mine.map((p) => [p.playerId, p.name]));
  for (const p of squad.data ?? []) {
    if (!options.has(p.playerId)) options.set(p.playerId, `${p.firstName} ${p.lastName}`);
  }
  const ids = [...options.keys()];

  const [form, setForm] = useState(EMPTY);
  const editing = form.id !== 0;
  const refresh = () => Promise.all([
    queryClient.invalidateQueries({ queryKey: ['absences'] }),
    queryClient.invalidateQueries({ queryKey: ['availability'] }),
  ]);
  const save = useMutation({
    mutationFn: () => {
      const body = { startDate: form.startDate, endDate: form.endDate, category: form.category, note: form.note || undefined };
      return editing
        ? unwrap(client.PUT('/api/absences/{absenceId}', { params: { path: { absenceId: form.id } }, body }))
        : unwrap(client.POST('/api/players/{playerId}/absences', { params: { path: { playerId: form.playerId || ids[0] } }, body }));
    },
    onSuccess: () => {
      setForm({ ...EMPTY, playerId: editing ? 0 : form.playerId });
      return refresh();
    },
  });
  const remove = useMutation({
    mutationFn: (absenceId: number) => unwrap(client.DELETE('/api/absences/{absenceId}', { params: { path: { absenceId } } })),
    onSuccess: (_, absenceId) => {
      if (form.id === absenceId) setForm(EMPTY);
      return refresh();
    },
  });

  function submit(e: FormEvent) {
    e.preventDefault();
    save.mutate();
  }
  const edit = (a: Absence) => {
    save.reset();
    setForm({ id: a.id, playerId: a.playerId, startDate: a.startDate, endDate: a.endDate, category: a.category, note: a.note ?? '' });
    globalThis.scrollTo?.({ top: 0, behavior: 'smooth' });
  };
  const askRemove = (a: Absence) => globalThis.confirm(t('absences.confirmRemove', { name: a.playerName })) && remove.mutate(a.id);

  if (myPlayers.isLoading || (hasRole('COACH') && teams.isLoading)) return <Loading />;
  const own = ownLists.flatMap((q) => q.data ?? []);
  const editedName = editing ? [...own, ...(teamAbsences.data ?? [])].find((a) => a.id === form.id)?.playerName : undefined;

  return (
    <>
      <PageHeader title={t('absences.title')} subtitle={t('absences.subtitle')}
        actions={<TeamSelect teams={staffTeams} value={team?.id} onChange={setChosenTeam} label={t('calendar.team')} />} />
      {ids.length === 0 ? (
        <Card><EmptyState text={t('absences.noPlayers', { name: user?.fullName })} /></Card>
      ) : (
        <div className="layout-split form-first">
          <Card title={editing ? t('absences.modify') : t('absences.register')}>
            <form className="form" onSubmit={submit}>
              {editing && <p className="editing-of"><Icon name="edit" size={16} />{editedName}</p>}
              {!editing && ids.length > 1 && (
                <Field label={t('absences.player')}>
                  <select value={form.playerId || ids[0]} onChange={(e) => setForm({ ...form, playerId: Number(e.target.value) })}>
                    {ids.map((id) => <option key={id} value={id}>{options.get(id)}</option>)}
                  </select>
                </Field>
              )}
              <div className="form-grid">
                <Field label={t('absences.from')}><input type="date" required value={form.startDate} onChange={(e) => setForm({ ...form, startDate: e.target.value })} /></Field>
                <Field label={t('absences.to')}><input type="date" required min={form.startDate} value={form.endDate} onChange={(e) => setForm({ ...form, endDate: e.target.value })} /></Field>
              </div>
              <Field label={t('absences.category')}>
                <select value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value as Category })}>
                  {CATEGORIES.map((c) => <option key={c} value={c}>{t(`absences.categories.${c}`)}</option>)}
                </select>
              </Field>
              <Field label={t('availability.note')} hint={t('availability.medicalPrivacy')}>
                <input maxLength={500} value={form.note} onChange={(e) => setForm({ ...form, note: e.target.value })} />
              </Field>
              <p className="muted small">{t('absences.help')}</p>
              <ErrorAlert error={save.error} />
              <div className="actions">
                <button className="btn btn-primary" disabled={save.isPending}>
                  {editing ? t('absences.saveChanges') : t('absences.registerButton')}
                </button>
                {editing && <button type="button" className="btn btn-ghost" onClick={() => setForm(EMPTY)}>{t('common.cancel')}</button>}
              </div>
            </form>
          </Card>
          <div className="stack">
            {mine.length > 0 && (
              <Card title={t('absences.list')}>
                <AbsenceList absences={own} editingId={form.id} onEdit={edit} onRemove={askRemove} />
              </Card>
            )}
            {team && (
              <Card title={t('absences.teamOf', { team: team.name })}>
                {teamAbsences.isLoading && <Loading />}
                <ErrorAlert error={teamAbsences.error} />
                {teamAbsences.data && (
                  <AbsenceList absences={teamAbsences.data} editingId={form.id} onEdit={edit} onRemove={askRemove} />
                )}
              </Card>
            )}
            <ErrorAlert error={remove.error} />
          </div>
        </div>
      )}
    </>
  );
}

function AbsenceList({ absences, editingId, onEdit, onRemove }: {
  absences: Absence[]; editingId: number; onEdit: (a: Absence) => void; onRemove: (a: Absence) => void;
}) {
  const { t } = useTranslation();
  const today = dayKey(new Date());
  const state = (a: Absence) => (a.endDate < today ? 'past' : a.startDate > today ? 'upcoming' : 'current');
  if (absences.length === 0) return <EmptyState text={t('absences.none')} />;
  return (
    <ul className="absence-list">
      {absences.map((a) => (
        <li key={a.id} className={`absence absence-${state(a)}${a.id === editingId ? ' is-editing' : ''}`}>
          <div className="absence-main">
            <span className="absence-head">
              <strong>{a.playerName}</strong>
              <span className="tag">{t(`absences.categories.${a.category}`)}</span>
              <span className={`pill pill-${state(a)}`}>{t(`absences.states.${state(a)}`)}</span>
            </span>
            <span className="absence-dates">
              <Icon name="calendar" size={15} />
              {formatShortDate(a.startDate)} <span aria-hidden="true">→</span> {formatShortDate(a.endDate)}
            </span>
            {a.note && <span className="muted small">{a.note}</span>}
          </div>
          <div className="actions">
            <button type="button" className="btn btn-sm" onClick={() => onEdit(a)}
              aria-label={t('absences.modifyOf', { name: a.playerName })}>
              <Icon name="edit" size={16} />{t('absences.modifyButton')}
            </button>
            <button type="button" className="btn btn-sm btn-ghost danger-text" onClick={() => onRemove(a)}
              aria-label={t('absences.removeOf', { name: a.playerName })}>
              <Icon name="trash" size={16} />{t('absences.cancel')}
            </button>
          </div>
        </li>
      ))}
    </ul>
  );
}
