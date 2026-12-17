import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { client, unwrap } from '../../api/client';
import { useAuth } from '../../auth/AuthContext';
import { Avatar, Card, EmptyState, ErrorAlert, Field, Loading, PageHeader } from '../../components/ui';
import { Icon } from '../../components/Icon';
import { useMyTeams } from './api';

/** My teams. The administration of the club lives in its own screen, only for managers. */
export function TeamsPage() {
  const { t } = useTranslation();
  const { user, hasRole } = useAuth();
  const teams = useMyTeams();
  const withoutRole = (user?.roles.length ?? 0) === 0;
  return (
    <>
      <PageHeader
        title={t('teams.title')}
        actions={hasRole('MANAGER') && (
          <Link className="btn" to="/club"><Icon name="shield" size={18} />{t('teams.manageClub')}</Link>
        )}
      />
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
      {withoutRole && <CreateClub />}
    </>
  );
}

/**
 * UC-02: somebody who does not belong to any team yet can found a club and becomes its
 * manager. Coaches, players and families do not see this form.
 */
function CreateClub() {
  const { t } = useTranslation();
  const { reloadRoles } = useAuth();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [club, setClub] = useState({ name: '', city: '' });
  const create = useMutation({
    mutationFn: () => unwrap(client.POST('/api/clubs', { body: club })),
    onSuccess: async () => {
      await reloadRoles();
      await queryClient.invalidateQueries();
      navigate('/club');
    },
  });

  function submit(e: FormEvent) {
    e.preventDefault();
    create.mutate();
  }

  return (
    <Card title={t('club.create')}>
      <p className="muted">{t('club.createHelp')}</p>
      <form className="form-grid" onSubmit={submit}>
        <Field label={t('club.name')}><input required maxLength={100} value={club.name} onChange={(e) => setClub({ ...club, name: e.target.value })} /></Field>
        <Field label={t('club.city')}><input required maxLength={100} value={club.city} onChange={(e) => setClub({ ...club, city: e.target.value })} /></Field>
        <ErrorAlert error={create.error} />
        <div className="actions">
          <button className="btn btn-primary" disabled={create.isPending}>{t('club.createButton')}</button>
        </div>
      </form>
    </Card>
  );
}
