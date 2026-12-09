import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useMutation, useQuery } from '@tanstack/react-query';
import { client, unwrap, type Schemas } from '../../api/client';
import { useAuth } from '../../auth/AuthContext';
import { tokenStore } from '../../auth/tokenStore';
import { Card, ErrorAlert, Field, Notice, PageHeader } from '../../components/ui';
import { LANGUAGES } from '../../i18n';

/** Preferences (language NFR-U3, e-mail reminders UC-14), password, children and right to erasure (NFR-L1). */
export function AccountPage() {
  const { t, i18n } = useTranslation();
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const children = useQuery({ queryKey: ['me', 'children'], queryFn: () => unwrap(client.GET('/api/me/children')) });
  const [passwords, setPasswords] = useState({ currentPassword: '', newPassword: '' });

  const update = useMutation({
    mutationFn: (body: Schemas['UpdatePreferencesRequest']) => unwrap(client.PATCH('/api/me', { body })),
    onSuccess: (u) => {
      tokenStore.updateUser(u);
      void i18n.changeLanguage(u.locale);
    },
  });
  const changePassword = useMutation({
    mutationFn: () => unwrap(client.POST('/api/me/password', { body: passwords })),
    onSuccess: () => setPasswords({ currentPassword: '', newPassword: '' }),
  });
  const erase = useMutation({
    mutationFn: () => unwrap(client.DELETE('/api/me')),
    onSuccess: async () => { await logout(); navigate('/login'); },
  });
  const eraseChild = useMutation({
    mutationFn: (playerId: number) => unwrap(client.DELETE('/api/players/{playerId}/personal-data', { params: { path: { playerId } } })),
    onSuccess: () => children.refetch(),
  });

  function submitPassword(e: FormEvent) {
    e.preventDefault();
    changePassword.mutate();
  }

  if (!user) return null;
  return (
    <>
      <PageHeader title={t('account.title')} />
      <div className="grid-2">
        <Card title={t('account.preferences')}>
          <div className="form">
            <p>{user.fullName} · {user.email}</p>
            <Field label={t('account.language')}>
              <select value={user.locale} onChange={(e) => update.mutate({ locale: e.target.value as Schemas['Locale'] })}>
                {LANGUAGES.map((l) => <option key={l} value={l}>{t(`account.languages.${l}`)}</option>)}
              </select>
            </Field>
            <label className="check">
              <input type="checkbox" checked={user.emailReminders}
                onChange={(e) => update.mutate({ emailReminders: e.target.checked })} />
              <span>{t('account.emailReminders')}</span>
            </label>
            <p className="muted small">{t('account.inAppAlways')}</p>
            <ErrorAlert error={update.error} />
          </div>
        </Card>
        <Card title={t('account.password')}>
          <form className="form" onSubmit={submitPassword}>
            <Field label={t('account.currentPassword')}>
              <input type="password" required autoComplete="current-password" value={passwords.currentPassword}
                onChange={(e) => setPasswords({ ...passwords, currentPassword: e.target.value })} />
            </Field>
            <Field label={t('account.newPassword')} hint={t('auth.passwordRule')}>
              <input type="password" required minLength={8} autoComplete="new-password" value={passwords.newPassword}
                onChange={(e) => setPasswords({ ...passwords, newPassword: e.target.value })} />
            </Field>
            <ErrorAlert error={changePassword.error} />
            {changePassword.isSuccess && <Notice>{t('account.passwordChanged')}</Notice>}
            <button className="btn" disabled={changePassword.isPending}>{t('account.changePassword')}</button>
          </form>
        </Card>
        {(children.data?.length ?? 0) > 0 && (
          <Card title={t('account.children')}>
            <ul className="player-list">
              {children.data!.map((c) => (
                <li key={c.playerId}>
                  <span>{c.firstName} {c.lastName} <span className="muted small">({t(`parentLinks.statuses.${c.status}`)})</span></span>
                  {c.status === 'APPROVED' && (
                    <button type="button" className="btn btn-ghost"
                      onClick={() => globalThis.confirm(t('account.confirmEraseChild')) && eraseChild.mutate(c.playerId)}>
                      {t('account.eraseChild')}
                    </button>
                  )}
                </li>
              ))}
            </ul>
            <ErrorAlert error={eraseChild.error} />
          </Card>
        )}
        <Card title={t('account.dangerZone')}>
          <p className="muted">{t('account.eraseHelp')}</p>
          <ErrorAlert error={erase.error} />
          <button type="button" className="btn btn-danger"
            onClick={() => globalThis.confirm(t('account.confirmErase')) && erase.mutate()}>
            {t('account.erase')}
          </button>
        </Card>
      </div>
    </>
  );
}
