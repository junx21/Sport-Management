import { useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../../auth/AuthContext';
import { ErrorAlert, Field } from '../../components/ui';
import { AuthLayout } from './LoginPage';

/** UC-01 Register. Passwords: at least 8 characters with letters and digits. */
export function RegisterPage() {
  const { t, i18n } = useTranslation();
  const { register } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const from = (location.state as { from?: string } | null)?.from ?? '/teams';
  const [form, setForm] = useState({ fullName: '', email: '', password: '' });
  const [error, setError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);
  const weak = form.password.length > 0 && !/^(?=.*[A-Za-z])(?=.*\d).{8,}$/.test(form.password);

  async function submit(e: FormEvent) {
    e.preventDefault();
    if (weak) return;
    setBusy(true);
    setError(null);
    try {
      await register({ ...form, locale: i18n.language === 'en' ? 'en' : 'es' });
      navigate(from, { replace: true });
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthLayout>
      <h1>{t('auth.registerTitle')}</h1>
      <form onSubmit={submit} className="form">
        <Field label={t('auth.fullName')}>
          <input required maxLength={100} autoComplete="name" value={form.fullName}
            onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
        </Field>
        <Field label={t('auth.email')}>
          <input type="email" required autoComplete="email" value={form.email}
            onChange={(e) => setForm({ ...form, email: e.target.value })} />
        </Field>
        <Field label={t('auth.password')} hint={t('auth.passwordRule')}>
          <input type="password" required minLength={8} autoComplete="new-password" value={form.password}
            aria-invalid={weak} onChange={(e) => setForm({ ...form, password: e.target.value })} />
        </Field>
        <p className="muted small">{t('auth.privacy')}</p>
        <ErrorAlert error={error} />
        <button type="submit" className="btn btn-primary btn-block" disabled={busy || weak}>
          {t('auth.register')}
        </button>
      </form>
      <p className="muted">
        {t('auth.haveAccount')} <Link to="/login" state={location.state}>{t('auth.login')}</Link>
      </p>
    </AuthLayout>
  );
}
