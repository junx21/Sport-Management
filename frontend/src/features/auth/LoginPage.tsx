import { useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../../auth/AuthContext';
import { ErrorAlert, Field } from '../../components/ui';
import { LanguageSwitcher } from '../../components/LanguageSwitcher';
import { APP_NAME } from '../../lib/brand';
import { Icon } from '../../components/Icon';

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
      <section className="auth-hero" aria-hidden="true">
        <div className="pitch-lines" />
        <div className="auth-hero-content">
          <div className="auth-brand light">
            <span className="brand-mark"><Icon name="ball" size={26} /></span> {APP_NAME}
          </div>
          <p className="auth-hero-title">{t('auth.heroTitle')}</p>
          <ul className="auth-features">
            <li><Icon name="calendar" /> {t('auth.feature1')}</li>
            <li><Icon name="check" /> {t('auth.feature2')}</li>
            <li><Icon name="clipboard" /> {t('auth.feature3')}</li>
            <li><Icon name="shield" /> {t('auth.feature4')}</li>
          </ul>
        </div>
      </section>
      <section className="auth-panel">
        <div className="auth-card">
          <div className="auth-card-top">
            <div className="auth-brand">
              <span className="brand-mark"><Icon name="ball" size={22} /></span> {APP_NAME}
            </div>
            <LanguageSwitcher />
          </div>
          <p className="muted">{t('auth.tagline')}</p>
          {children}
        </div>
      </section>
    </div>
  );
}
