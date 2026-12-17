import { useState, type FormEvent } from 'react';
import { Link } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { client, unwrap } from '../../api/client';
import { useAuth } from '../../auth/AuthContext';
import { Card, EmptyState, ErrorAlert, Field, Notice, PageHeader } from '../../components/ui';

/** UC-02: administration of the club, only for its manager: seasons, teams and coaches. */
export function ClubPage() {
  const { t } = useTranslation();
  const { hasRole, reloadRoles } = useAuth();
  const queryClient = useQueryClient();
  const isManager = hasRole('MANAGER');
  const clubs = useQuery({ queryKey: ['clubs', 'mine'], enabled: isManager, queryFn: () => unwrap(client.GET('/api/clubs/mine')) });
  const seasons = useQuery({ queryKey: ['seasons'], enabled: isManager, queryFn: () => unwrap(client.GET('/api/seasons')) });
  const [season, setSeason] = useState({ label: '', startDate: '', endDate: '' });
  const [team, setTeam] = useState({ clubId: 0, seasonId: 0, name: '', category: '' });
  const [coach, setCoach] = useState({ teamId: 0, email: '' });

  const refresh = () => queryClient.invalidateQueries();
  const createSeason = useMutation({
    mutationFn: () => unwrap(client.POST('/api/seasons', { body: season })),
    onSuccess: refresh,
  });
  const createTeam = useMutation({
    mutationFn: () => unwrap(client.POST('/api/clubs/{clubId}/teams', {
      params: { path: { clubId: team.clubId || clubs.data![0].id } },
      body: { seasonId: team.seasonId, name: team.name, category: team.category },
    })),
    onSuccess: () => { setTeam({ ...team, name: '', category: '' }); return refresh(); },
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

  if (!isManager) {
    return (
      <>
        <PageHeader title={t('club.title')} />
        <Notice>{t('club.onlyManager')}</Notice>
      </>
    );
  }

  return (
    <>
      <PageHeader title={t('club.title')} subtitle={clubs.data?.map((c) => `${c.name} · ${c.city}`).join(' / ')} />
      <div className="layout-split">
        <Card title={t('club.teams', { count: managedTeams.data?.length ?? 0 })}>
          {managedTeams.data?.length === 0 && <EmptyState text={t('club.noTeams')} />}
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>{t('club.team')}</th><th>{t('club.category')}</th><th>{t('club.season')}</th><th /></tr>
              </thead>
              <tbody>
                {managedTeams.data?.map((tm) => (
                  <tr key={tm.id}>
                    <td><strong>{tm.name}</strong></td>
                    <td>{tm.category}</td>
                    <td>{tm.seasonLabel}</td>
                    <td className="cell-action"><Link to={`/teams/${tm.id}/members`}>{t('teams.members')}</Link></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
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
            {assignCoach.isSuccess && <Notice>{t('club.coachDone')}</Notice>}
            <button className="btn btn-primary" disabled={assignCoach.isPending}>{t('club.assign')}</button>
          </form>
        </Card>
      </div>
      <div className="grid-2">
        <Card title={t('club.newTeam')}>
          <form className="form-grid" onSubmit={submit(() => createTeam.mutate())}>
            {(clubs.data?.length ?? 0) > 1 && (
              <Field label={t('club.club')}>
                <select required value={team.clubId || ''} onChange={(e) => setTeam({ ...team, clubId: Number(e.target.value) })}>
                  <option value="">—</option>
                  {clubs.data?.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                </select>
              </Field>
            )}
            <Field label={t('club.season')}>
              <select required value={team.seasonId || ''} onChange={(e) => setTeam({ ...team, seasonId: Number(e.target.value) })}>
                <option value="">—</option>
                {seasons.data?.map((s) => <option key={s.id} value={s.id}>{s.label}</option>)}
              </select>
            </Field>
            <Field label={t('club.teamName')}><input required maxLength={100} value={team.name} onChange={(e) => setTeam({ ...team, name: e.target.value })} /></Field>
            <Field label={t('club.category')}><input required maxLength={30} placeholder="U14" value={team.category} onChange={(e) => setTeam({ ...team, category: e.target.value })} /></Field>
            <ErrorAlert error={createTeam.error} />
            <div className="actions">
              <button className="btn btn-primary" disabled={createTeam.isPending}>{t('club.createTeam')}</button>
            </div>
          </form>
        </Card>
        <Card title={t('club.newSeason')}>
          <form className="form-grid" onSubmit={submit(() => createSeason.mutate())}>
            <Field label={t('club.seasonLabel')}><input required maxLength={20} placeholder="2026/27" value={season.label} onChange={(e) => setSeason({ ...season, label: e.target.value })} /></Field>
            <span />
            <Field label={t('club.start')}><input type="date" required value={season.startDate} onChange={(e) => setSeason({ ...season, startDate: e.target.value })} /></Field>
            <Field label={t('club.end')}><input type="date" required value={season.endDate} onChange={(e) => setSeason({ ...season, endDate: e.target.value })} /></Field>
            <ErrorAlert error={createSeason.error} />
            <div className="actions">
              <button className="btn" disabled={createSeason.isPending}>{t('club.createSeason')}</button>
            </div>
          </form>
        </Card>
      </div>
    </>
  );
}
