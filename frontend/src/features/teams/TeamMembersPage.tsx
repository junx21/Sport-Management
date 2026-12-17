import { useState, type FormEvent } from 'react';
import { Link, useParams } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { client, unwrap, type Schemas } from '../../api/client';
import { Avatar, Card, EmptyState, ErrorAlert, Field, Loading, PageHeader } from '../../components/ui';
import { Icon } from '../../components/Icon';
import { formatDate, formatShortDate } from '../../lib/dates';
import { useIsStaff, useSquad, useStaff } from './api';

/** Squad and staff; for coaches also invitations (UC-03), parent links (UC-04) and absences. */
export function TeamMembersPage() {
  const teamId = Number(useParams().teamId);
  const { t } = useTranslation();
  const team = useQuery({
    queryKey: ['teams', teamId],
    queryFn: () => unwrap(client.GET('/api/teams/{teamId}', { params: { path: { teamId } } })),
  });
  const squad = useSquad(teamId);
  const staff = useStaff(teamId);
  const isStaff = useIsStaff(teamId);

  return (
    <>
      <PageHeader title={team.data ? team.data.name : t('teams.members')}
        subtitle={team.data && `${team.data.clubName} · ${team.data.category} · ${team.data.seasonLabel}`}
        actions={<Link className="btn" to="/teams"><Icon name="chevronLeft" size={18} />{t('teams.title')}</Link>} />
      <ErrorAlert error={team.error} />
      <div className="layout-split">
        <Card title={t('teams.squad', { count: squad.data?.length ?? 0 })}>
          {squad.isLoading && <Loading />}
          {squad.data?.length === 0 && <EmptyState text={t('teams.emptySquad')} />}
          <ul className="player-list squad-list">
            {squad.data?.map((p) => (
              <li key={p.playerId}>
                <span className="player-cell">
                  <span className="shirt" aria-hidden="true">{p.shirtNumber ?? '–'}</span>
                  <span>{p.firstName} {p.lastName}</span>
                </span>
                <span className="muted small">
                  {p.preferredPosition ? t(`positions.${p.preferredPosition}`) : ''}
                  {p.under14 ? ` · ${t('teams.under14')}` : ''}
                </span>
              </li>
            ))}
          </ul>
        </Card>
        <div className="stack">
          <Card title={t('teams.staff')}>
            <ul className="player-list">
              {staff.data?.map((s) => (
                <li key={s.userId}>
                  <span className="player-cell"><Avatar name={s.fullName} size="sm" /><span>{s.fullName}</span></span>
                  <span className="muted small">{t(`teams.staffRoles.${s.role}`)}</span>
                </li>
              ))}
            </ul>
          </Card>
          {isStaff && <ParentLinksCard teamId={teamId} />}
          {isStaff && <InviteCard teamId={teamId} />}
          {isStaff && <TeamAbsencesCard teamId={teamId} />}
        </div>
      </div>
    </>
  );
}

function InviteCard({ teamId }: { teamId: number }) {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const [emails, setEmails] = useState('');
  const [role, setRole] = useState<Schemas['InvitationRole']>('PLAYER');
  const pending = useQuery({
    queryKey: ['teams', teamId, 'invitations'],
    queryFn: () => unwrap(client.GET('/api/teams/{teamId}/invitations', { params: { path: { teamId } } })),
  });
  const invite = useMutation({
    mutationFn: () => unwrap(client.POST('/api/teams/{teamId}/invitations', {
      params: { path: { teamId } },
      body: { role, emails: emails.split(/[\s,;]+/).filter(Boolean) },
    })),
    onSuccess: () => {
      setEmails('');
      return queryClient.invalidateQueries({ queryKey: ['teams', teamId, 'invitations'] });
    },
  });

  function submit(e: FormEvent) {
    e.preventDefault();
    invite.mutate();
  }

  return (
    <Card title={t('invite.send')}>
      <form className="form" onSubmit={submit}>
        <Field label={t('invite.emails')} hint={t('invite.emailsHint')}>
          <textarea required rows={3} value={emails} onChange={(e) => setEmails(e.target.value)} />
        </Field>
        <Field label={t('invite.role')}>
          <select value={role} onChange={(e) => setRole(e.target.value as Schemas['InvitationRole'])}>
            <option value="PLAYER">{t('invite.roles.PLAYER')}</option>
            <option value="PARENT">{t('invite.roles.PARENT')}</option>
            <option value="COACH">{t('invite.roles.COACH')}</option>
          </select>
        </Field>
        <ErrorAlert error={invite.error} />
        <button className="btn btn-primary" disabled={invite.isPending}>{t('invite.sendButton')}</button>
      </form>
      {(pending.data?.length ?? 0) > 0 && (
        <>
          <h3>{t('invite.pending')}</h3>
          <ul className="player-list">
            {pending.data!.map((i) => (
              <li key={i.id}><span>{i.email}</span><span className="muted small">{t(`invite.roles.${i.role}`)} · {formatDate(i.expiresAt)}</span></li>
            ))}
          </ul>
        </>
      )}
    </Card>
  );
}

function ParentLinksCard({ teamId }: { teamId: number }) {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const links = useQuery({
    queryKey: ['teams', teamId, 'parent-links'],
    queryFn: () => unwrap(client.GET('/api/teams/{teamId}/parent-links', { params: { path: { teamId } } })),
  });
  const decide = useMutation({
    mutationFn: ({ link, approve }: { link: Schemas['ParentLinkView']; approve: boolean }) => {
      const params = { path: { parentUserId: link.parentUserId, playerId: link.playerId } };
      return approve
        ? unwrap(client.POST('/api/parent-links/{parentUserId}/{playerId}/approve', { params }))
        : unwrap(client.POST('/api/parent-links/{parentUserId}/{playerId}/reject', { params }));
    },
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['teams', teamId] }),
  });
  return (
    <Card title={t('parentLinks.title')}>
      {links.data?.length === 0 && <EmptyState text={t('parentLinks.none')} />}
      <ul className="player-list">
        {links.data?.map((l) => (
          <li key={`${l.parentUserId}-${l.playerId}`}>
            <span>{t('parentLinks.request', { parent: l.parentName, player: l.playerName })}</span>
            <span className="actions">
              <button type="button" className="btn btn-available" onClick={() => decide.mutate({ link: l, approve: true })}>{t('parentLinks.approve')}</button>
              <button type="button" className="btn" onClick={() => decide.mutate({ link: l, approve: false })}>{t('parentLinks.reject')}</button>
            </span>
          </li>
        ))}
      </ul>
      <ErrorAlert error={decide.error} />
    </Card>
  );
}

function TeamAbsencesCard({ teamId }: { teamId: number }) {
  const { t } = useTranslation();
  const absences = useQuery({
    queryKey: ['absences', 'team', teamId],
    queryFn: () => unwrap(client.GET('/api/teams/{teamId}/absences', { params: { path: { teamId } } })),
  });
  return (
    <Card title={t('absences.teamTitle')} actions={<Link to="/absences">{t('absences.manage')}</Link>}>
      {absences.data?.length === 0 && <EmptyState text={t('absences.none')} />}
      <ul className="player-list">
        {absences.data?.map((a) => (
          <li key={a.id}>
            <span>{a.playerName}</span>
            <span className="muted small">{formatShortDate(a.startDate)} → {formatShortDate(a.endDate)} · {t(`absences.categories.${a.category}`)}{a.note ? ` · ${a.note}` : ''}</span>
          </li>
        ))}
      </ul>
    </Card>
  );
}
