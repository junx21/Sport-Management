import { useState, type FormEvent } from 'react';
import { useTranslation } from 'react-i18next';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { client, unwrap, type Schemas } from '../../api/client';
import { useAuth } from '../../auth/AuthContext';
import { Avatar, Card, EmptyState, ErrorAlert, Field, Loading, Notice, PageHeader } from '../../components/ui';
import { Icon } from '../../components/Icon';
import { formatDate } from '../../lib/dates';
import { useMyTeams, useSquad } from '../teams/api';

type Child = Schemas['ChildView'];

/** UC-04: the children of a parent. Add another child, correct their data or erase it (NFR-L1). */
export function ChildrenPage() {
  const { t } = useTranslation();
  const children = useQuery({ queryKey: ['me', 'children'], queryFn: () => unwrap(client.GET('/api/me/children')) });
  const teams = useMyTeams();
  const [editing, setEditing] = useState<number | null>(null);
  const teamName = (id: number) => teams.data?.find((team) => team.id === id)?.name;
  const myTeamIds = new Set((children.data ?? []).flatMap((c) => c.teamIds));
  const myTeams = (teams.data ?? []).filter((team) => myTeamIds.has(team.id));

  return (
    <>
      <PageHeader title={t('children.title')} subtitle={t('children.subtitle')} />
      {children.isLoading && <Loading />}
      <ErrorAlert error={children.error} />
      <div className="layout-split">
        <Card title={t('children.list')}>
          {children.data?.length === 0 && <EmptyState text={t('children.none')} />}
          <ul className="child-list">
            {children.data?.map((child) => (
              <li key={child.playerId} className="child">
                {editing === child.playerId
                  ? <ChildForm child={child} onDone={() => setEditing(null)} />
                  : <ChildRow child={child} teams={child.teamIds.map(teamName).filter(Boolean).join(', ')}
                      onEdit={() => setEditing(child.playerId)} />}
              </li>
            ))}
          </ul>
        </Card>
        <AddChild teams={myTeams} />
      </div>
    </>
  );
}

function ChildRow({ child, teams, onEdit }: { child: Child; teams: string; onEdit: () => void }) {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const erase = useMutation({
    mutationFn: () => unwrap(client.DELETE('/api/players/{playerId}/personal-data', { params: { path: { playerId: child.playerId } } })),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['me'] }),
  });
  const name = `${child.firstName} ${child.lastName}`;
  return (
    <>
      <div className="child-head">
        <Avatar name={name} size="lg" />
        <div className="child-text">
          <strong>{name}</strong>
          <span className="muted small">{formatDate(child.birthDate)}{teams ? ` · ${teams}` : ''}</span>
        </div>
        <span className={`pill pill-${child.status.toLowerCase()}`}>{t(`parentLinks.statuses.${child.status}`)}</span>
      </div>
      {child.status === 'PENDING' && <p className="muted small">{t('children.pendingHelp')}</p>}
      {child.status === 'APPROVED' && (
        <div className="actions">
          <button type="button" className="btn btn-sm" onClick={onEdit}>
            <Icon name="edit" size={16} />{t('children.edit', { name: child.firstName })}
          </button>
          <button type="button" className="btn btn-sm btn-ghost danger-text"
            onClick={() => globalThis.confirm(t('account.confirmEraseChild')) && erase.mutate()}>
            <Icon name="trash" size={16} />{t('account.eraseChild')}
          </button>
        </div>
      )}
      <ErrorAlert error={erase.error} />
    </>
  );
}

function ChildForm({ child, onDone }: { child: Child; onDone: () => void }) {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const [form, setForm] = useState({ firstName: child.firstName, lastName: child.lastName, birthDate: child.birthDate });
  const save = useMutation({
    mutationFn: () => unwrap(client.PATCH('/api/players/{playerId}', { params: { path: { playerId: child.playerId } }, body: form })),
    onSuccess: async () => {
      await queryClient.invalidateQueries();
      onDone();
    },
  });

  function submit(e: FormEvent) {
    e.preventDefault();
    save.mutate();
  }

  return (
    <form className="form-grid" onSubmit={submit}>
      <Field label={t('common.firstName')}>
        <input required maxLength={100} value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} />
      </Field>
      <Field label={t('common.lastName')}>
        <input required maxLength={100} value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} />
      </Field>
      <Field label={t('common.birthDate')}>
        <input type="date" required value={form.birthDate} onChange={(e) => setForm({ ...form, birthDate: e.target.value })} />
      </Field>
      <ErrorAlert error={save.error} />
      <div className="actions">
        <button className="btn btn-primary" disabled={save.isPending}>{t('common.save')}</button>
        <button type="button" className="btn btn-ghost" onClick={onDone}>{t('common.cancel')}</button>
      </div>
    </form>
  );
}

const EMPTY = { existing: false, existingPlayerId: 0, firstName: '', lastName: '', birthDate: '', guardianConsent: false };

/** "Add my child": a new profile, or a player who is already in the squad. The coach approves it. */
function AddChild({ teams }: { teams: Schemas['TeamView'][] }) {
  const { t } = useTranslation();
  const { reloadRoles } = useAuth();
  const queryClient = useQueryClient();
  const [teamId, setTeamId] = useState(0);
  const [form, setForm] = useState(EMPTY);
  const team = teamId || teams[0]?.id;
  const squad = useSquad(form.existing ? team : undefined);
  const add = useMutation({
    mutationFn: () => unwrap(client.POST('/api/teams/{teamId}/children', {
      params: { path: { teamId: team! } },
      body: form.existing
        ? { existingPlayerId: form.existingPlayerId, guardianConsent: form.guardianConsent }
        : { firstName: form.firstName, lastName: form.lastName, birthDate: form.birthDate, guardianConsent: form.guardianConsent },
    })),
    onSuccess: async () => {
      setForm(EMPTY);
      await reloadRoles();
      await queryClient.invalidateQueries({ queryKey: ['me'] });
    },
  });

  function submit(e: FormEvent) {
    e.preventDefault();
    add.mutate();
  }

  if (teams.length === 0) {
    return <Card title={t('children.add')}><p className="muted">{t('children.needInvitation')}</p></Card>;
  }
  return (
    <Card title={t('children.add')}>
      <form className="form" onSubmit={submit}>
        {teams.length > 1 && (
          <Field label={t('club.team')}>
            <select value={team} onChange={(e) => setTeamId(Number(e.target.value))}>
              {teams.map((x) => <option key={x.id} value={x.id}>{x.name}</option>)}
            </select>
          </Field>
        )}
        <div className="segmented" role="group" aria-label={t('children.kind')}>
          <button type="button" aria-pressed={!form.existing} onClick={() => setForm({ ...form, existing: false })}>{t('children.newProfile')}</button>
          <button type="button" aria-pressed={form.existing} onClick={() => setForm({ ...form, existing: true })}>{t('children.inSquad')}</button>
        </div>
        {form.existing ? (
          <Field label={t('absences.player')}>
            <select required value={form.existingPlayerId || ''} onChange={(e) => setForm({ ...form, existingPlayerId: Number(e.target.value) })}>
              <option value="">—</option>
              {squad.data?.map((p) => <option key={p.playerId} value={p.playerId}>{p.firstName} {p.lastName}</option>)}
            </select>
          </Field>
        ) : (
          <>
            <Field label={t('common.firstName')}>
              <input required maxLength={100} value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} />
            </Field>
            <Field label={t('common.lastName')}>
              <input required maxLength={100} value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} />
            </Field>
            <Field label={t('common.birthDate')}>
              <input type="date" required value={form.birthDate} onChange={(e) => setForm({ ...form, birthDate: e.target.value })} />
            </Field>
          </>
        )}
        <label className="check">
          <input type="checkbox" required checked={form.guardianConsent}
            onChange={(e) => setForm({ ...form, guardianConsent: e.target.checked })} />
          <span>{t('invite.consent')}</span>
        </label>
        <p className="muted small">{t('children.addHelp')}</p>
        <ErrorAlert error={add.error ?? squad.error} />
        {add.isSuccess && <Notice>{t('children.added')}</Notice>}
        <button className="btn btn-primary" disabled={add.isPending}>{t('children.addButton')}</button>
      </form>
    </Card>
  );
}
