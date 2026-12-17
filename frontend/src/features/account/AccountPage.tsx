import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useMutation } from '@tanstack/react-query';
import { client, unwrap, type Schemas } from '../../api/client';
import { useAuth } from '../../auth/AuthContext';
import { tokenStore, type CurrentUser } from '../../auth/tokenStore';
import { Avatar, ErrorAlert, Field, Notice, PageHeader } from '../../components/ui';
import { Icon, type IconName } from '../../components/Icon';
import { LANGUAGES } from '../../i18n';

type Section = 'preferences' | 'password' | 'erase';
const SECTIONS: { id: Section; key: string; icon: IconName }[] = [
  { id: 'preferences', key: 'account.preferences', icon: 'sliders' },
  { id: 'password', key: 'account.password', icon: 'lock' },
  { id: 'erase', key: 'account.dangerZone', icon: 'trash' },
];

/**
 * My account: preferences (name, language NFR-U3, e-mail reminders UC-14), password and
 * right to erasure (NFR-L1). The children of a parent have their own screen.
 */
export function AccountPage() {
  const { t } = useTranslation();
  const { user } = useAuth();
  const [section, setSection] = useState<Section>('preferences');
  if (!user) return null;
  return (
    <>
      <PageHeader title={t('account.title')} />
      <div className="settings">
        <div className="settings-side">
          <div className="settings-user">
            <Avatar name={user.fullName} size="lg" />
            <span className="user-meta">
              <strong>{user.fullName}</strong>
              <span className="muted small">{user.email}</span>
            </span>
          </div>
          <nav className="settings-nav" aria-label={t('account.sections')}>
            {SECTIONS.map((s) => (
              <button key={s.id} type="button" className={s.id === 'erase' ? 'danger-text' : ''}
                aria-current={section === s.id ? 'page' : undefined} onClick={() => setSection(s.id)}>
                <Icon name={s.icon} size={18} />{t(s.key)}
              </button>
            ))}
          </nav>
        </div>
        <section className="card settings-panel">
          {section === 'preferences' && <Preferences user={user} />}
          {section === 'password' && <Password />}
          {section === 'erase' && <Erase />}
        </section>
      </div>
    </>
  );
}

function Preferences({ user }: { user: CurrentUser }) {
  const { t, i18n } = useTranslation();
  const [name, setName] = useState(user.fullName);
  const update = useMutation({
    mutationFn: (body: Schemas['UpdatePreferencesRequest']) => unwrap(client.PATCH('/api/me', { body })),
    onSuccess: (u) => {
      tokenStore.updateUser(u);
      void i18n.changeLanguage(u.locale);
    },
  });
  const rename = useMutation({
    mutationFn: () => unwrap(client.PATCH('/api/me', { body: { fullName: name.trim() } })),
    onSuccess: (u) => tokenStore.updateUser(u),
  });

  function submitName(e: FormEvent) {
    e.preventDefault();
    rename.mutate();
  }

  return (
    <>
      <h2>{t('account.preferences')}</h2>
      <form className="form settings-block" onSubmit={submitName}>
        <Field label={t('auth.fullName')} hint={t('account.nameHint')}>
          <input required maxLength={100} autoComplete="name" value={name} onChange={(e) => setName(e.target.value)} />
        </Field>
        <Field label={t('auth.email')}>
          <input value={user.email} readOnly disabled />
        </Field>
        <ErrorAlert error={rename.error} />
        {rename.isSuccess && <Notice>{t('account.nameSaved')}</Notice>}
        <div className="actions">
          <button className="btn btn-primary" disabled={rename.isPending || name.trim() === user.fullName || !name.trim()}>
            {t('account.saveName')}
          </button>
        </div>
      </form>
      <div className="form settings-block">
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
    </>
  );
}

function Password() {
  const { t } = useTranslation();
  const [passwords, setPasswords] = useState({ currentPassword: '', newPassword: '' });
  const change = useMutation({
    mutationFn: () => unwrap(client.POST('/api/me/password', { body: passwords })),
    onSuccess: () => setPasswords({ currentPassword: '', newPassword: '' }),
  });

  function submit(e: FormEvent) {
    e.preventDefault();
    change.mutate();
  }

  return (
    <>
      <h2>{t('account.password')}</h2>
      <form className="form settings-block" onSubmit={submit}>
        <Field label={t('account.currentPassword')}>
          <input type="password" required autoComplete="current-password" value={passwords.currentPassword}
            onChange={(e) => setPasswords({ ...passwords, currentPassword: e.target.value })} />
        </Field>
        <Field label={t('account.newPassword')} hint={t('auth.passwordRule')}>
          <input type="password" required minLength={8} autoComplete="new-password" value={passwords.newPassword}
            onChange={(e) => setPasswords({ ...passwords, newPassword: e.target.value })} />
        </Field>
        <ErrorAlert error={change.error} />
        {change.isSuccess && <Notice>{t('account.passwordChanged')}</Notice>}
        <div className="actions">
          <button className="btn btn-primary" disabled={change.isPending}>{t('account.changePassword')}</button>
        </div>
      </form>
    </>
  );
}

function Erase() {
  const { t } = useTranslation();
  const { logout } = useAuth();
  const navigate = useNavigate();
  const erase = useMutation({
    mutationFn: () => unwrap(client.DELETE('/api/me')),
    onSuccess: async () => { await logout(); navigate('/login'); },
  });
  return (
    <>
      <h2>{t('account.dangerZone')}</h2>
      <div className="settings-block">
        <p className="muted">{t('account.eraseHelp')}</p>
        <ErrorAlert error={erase.error} />
        <button type="button" className="btn btn-danger" disabled={erase.isPending}
          onClick={() => globalThis.confirm(t('account.confirmErase')) && erase.mutate()}>
          {t('account.erase')}
        </button>
      </div>
    </>
  );
}
