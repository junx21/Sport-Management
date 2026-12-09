import { useState, type FormEvent } from 'react';
import { Link } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { client, unwrap } from '../../api/client';
import { useAuth } from '../../auth/AuthContext';
import { Avatar, Card, EmptyState, ErrorAlert, Field, Loading, PageHeader } from '../../components/ui';
import { Icon } from '../../components/Icon';
import { useMyTeams } from './api';

/** My teams, and for managers the club administration (UC-02). */
export function TeamsPage() {
  const { t } = useTranslation();
  const teams = useMyTeams();
  return (
    <>
      <PageHeader title={t('teams.title')} />
      {teams.isLoading && <Loading />}
      <ErrorAlert error={teams.error} />
      {teams.data && teams.data.length === 0 && <Card><EmptyState text={t('teams.none')} /></Card>}
      <div className="team-grid">
        {teams.data?.map((team) => (
          <article key={team.id} className="team-card">
            <div className="team-card-head">
              <Avatar name={team.name} size="lg" />
              <div>
                <h2>{team.name}</h2>
                <p className="muted">{team.clubName}</p>
              </div>
            </div>
            <div className="team-tags">
              <span className="tag">{team.category}</span>
              <span className="tag">{team.seasonLabel}</span>
            </div>
            <div className="actions">
              <Link className="btn btn-sm" to={`/teams/${team.id}/members`}><Icon name="users" size={16} />{t('teams.members')}</Link>
              <Link className="btn btn-sm" to={`/teams/${team.id}/announcements`}><Icon name="megaphone" size={16} />{t('teams.announcements')}</Link>
            </div>
          </article>
        ))}
      </div>
      <ClubAdmin />
    </>
  );
}

function ClubAdmin() {
  const { t } = useTranslation();
  const { hasRole, reloadRoles } = useAuth();
  const queryClient = useQueryClient();
  const clubs = useQuery({ queryKey: ['clubs', 'mine'], queryFn: () => unwrap(client.GET('/api/clubs/mine')) });
  const seasons = useQuery({ queryKey: ['seasons'], queryFn: () => unwrap(client.GET('/api/seasons')) });
  const [club, setClub] = useState({ name: '', city: '' });
  const [season, setSeason] = useState({ label: '', startDate: '', endDate: '' });
  const [team, setTeam] = useState({ clubId: 0, seasonId: 0, name: '', category: '' });
  const [coach, setCoach] = useState({ teamId: 0, email: '' });

  const refresh = () => queryClient.invalidateQueries();
  const createClub = useMutation({
    mutationFn: () => unwrap(client.POST('/api/clubs', { body: club })),
    onSuccess: async () => { setClub({ name: '', city: '' }); await reloadRoles(); await refresh(); },
  });
  const createSeason = useMutation({
    mutationFn: () => unwrap(client.POST('/api/seasons', { body: season })),
    onSuccess: refresh,
  });
  const createTeam = useMutation({
    mutationFn: () => unwrap(client.POST('/api/clubs/{clubId}/teams', {
      params: { path: { clubId: team.clubId } },
      body: { seasonId: team.seasonId, name: team.name, category: team.category },
    })),
    onSuccess: refresh,
  });
  const assignCoach = useMutation({
    mutationFn: () => unwrap(client.POST('/api/teams/{teamId}/staff', {
      params: { path: { teamId: coach.teamId } }, body: { email: coach.email },
    })),
    onSuccess: async () => { setCoach({ ...coach, email: '' }); await reloadRoles(); await refresh(); },
  });
  const managedTeams = useQuery({
    queryKey: ['clubs', clubs.data?.map((c) => c.id), 'teams'],
    enabled: !!clubs.data?.length,
    queryFn: async () => (await Promise.all(clubs.data!.map((c) =>
      unwrap(client.GET('/api/clubs/{clubId}/teams', { params: { path: { clubId: c.id } } }))))).flat(),
  });

  const submit = (fn: () => void) => (e: FormEvent) => { e.preventDefault(); fn(); };
  const isManager = hasRole('MANAGER');

  return (
    <div className="grid-2">
      <Card title={t('club.create')}>
        <form className="form" onSubmit={submit(() => createClub.mutate())}>
          <Field label={t('club.name')}><input required maxLength={100} value={club.name} onChange={(e) => setClub({ ...club, name: e.target.value })} /></Field>
          <Field label={t('club.city')}><input required maxLength={100} value={club.city} onChange={(e) => setClub({ ...club, city: e.target.value })} /></Field>
          <ErrorAlert error={createClub.error} />
          <button className="btn btn-primary" disabled={createClub.isPending}>{t('club.createButton')}</button>
        </form>
      </Card>
      {isManager && (
        <>
          <Card title={t('club.newSeason')}>
            <form className="form" onSubmit={submit(() => createSeason.mutate())}>
              <Field label={t('club.seasonLabel')}><input required maxLength={20} placeholder="2026/27" value={season.label} onChange={(e) => setSeason({ ...season, label: e.target.value })} /></Field>
              <Field label={t('club.start')}><input type="date" required value={season.startDate} onChange={(e) => setSeason({ ...season, startDate: e.target.value })} /></Field>
              <Field label={t('club.end')}><input type="date" required value={season.endDate} onChange={(e) => setSeason({ ...season, endDate: e.target.value })} /></Field>
              <ErrorAlert error={createSeason.error} />
              <button className="btn" disabled={createSeason.isPending}>{t('common.create')}</button>
            </form>
          </Card>
          <Card title={t('club.newTeam')}>
            <form className="form" onSubmit={submit(() => createTeam.mutate())}>
              <Field label={t('club.club')}>
                <select required value={team.clubId || ''} onChange={(e) => setTeam({ ...team, clubId: Number(e.target.value) })}>
                  <option value="">—</option>
                  {clubs.data?.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                </select>
              </Field>
              <Field label={t('club.season')}>
                <select required value={team.seasonId || ''} onChange={(e) => setTeam({ ...team, seasonId: Number(e.target.value) })}>
                  <option value="">—</option>
                  {seasons.data?.map((s) => <option key={s.id} value={s.id}>{s.label}</option>)}
                </select>
              </Field>
              <Field label={t('club.teamName')}><input required maxLength={100} value={team.name} onChange={(e) => setTeam({ ...team, name: e.target.value })} /></Field>
              <Field label={t('club.category')}><input required maxLength={30} placeholder="U14" value={team.category} onChange={(e) => setTeam({ ...team, category: e.target.value })} /></Field>
              <ErrorAlert error={createTeam.error} />
              <button className="btn" disabled={createTeam.isPending}>{t('common.create')}</button>
            </form>
          </Card>
          <Card title={t('club.assignCoach')}>
            <form className="form" onSubmit={submit(() => assignCoach.mutate())}>
              <Field label={t('club.team')}>
                <select required value={coach.teamId || ''} onChange={(e) => setCoach({ ...coach, teamId: Number(e.target.value) })}>
                  <option value="">—</option>
                  {managedTeams.data?.map((tm) => <option key={tm.id} value={tm.id}>{tm.name} ({tm.seasonLabel})</option>)}
                </select>
              </Field>
              <Field label={t('auth.email')} hint={t('club.coachHint')}>
                <input type="email" required value={coach.email} onChange={(e) => setCoach({ ...coach, email: e.target.value })} />
              </Field>
              <ErrorAlert error={assignCoach.error} />
              {assignCoach.isSuccess && <p className="alert alert-info">{t('club.coachDone')}</p>}
              <button className="btn" disabled={assignCoach.isPending}>{t('club.assign')}</button>
            </form>
          </Card>
        </>
      )}
    </div>
  );
}
