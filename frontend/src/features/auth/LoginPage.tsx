import { useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../../auth/AuthContext';
import { ErrorAlert, Field } from '../../components/ui';
import { LanguageSwitcher } from '../../components/LanguageSwitcher';
import { APP_NAME } from '../../lib/brand';

/** UC-01 Log in. */
export function LoginPage() {
  const { t } = useTranslation();
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const from = (location.state as { from?: string } | null)?.from ?? '/calendar';
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);

  async function submit(e: FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await login(email, password);
      navigate(from, { replace: true });
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthLayout>
      <h1>{t('auth.loginTitle')}</h1>
      <form onSubmit={submit} className="form">
        <Field label={t('auth.email')}>
          <input type="email" autoComplete="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
        </Field>
        <Field label={t('auth.password')}>
          <input
            type="password"
            autoComplete="current-password"
            required
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
        </Field>
        <ErrorAlert error={error} />
        <button type="submit" className="btn btn-primary btn-block" disabled={busy}>
          {t('auth.login')}
        </button>
      </form>
      <p className="muted">
        {t('auth.noAccount')} <Link to="/register" state={location.state}>{t('auth.register')}</Link>
      </p>
    </AuthLayout>
  );
}

export function AuthLayout({ children }: { children: React.ReactNode }) {
  const { t } = useTranslation();
  return (
    <div className="auth-page">
      <div className="auth-card">
        <div className="auth-brand">
          <span aria-hidden="true">⚽</span> {APP_NAME}
          <LanguageSwitcher />
        </div>
        <p className="muted">{t('auth.tagline')}</p>
        {children}
      </div>
    </div>
  );
}
