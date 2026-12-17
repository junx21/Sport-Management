import { cloneElement, isValidElement, useId, type ReactElement, type ReactNode } from 'react';
import { useTranslation } from 'react-i18next';
import type { Schemas } from '../api/client';
import { useErrorMessage } from '../lib/useApiError';
import { Icon } from './Icon';

export function Loading() {
  const { t } = useTranslation();
  return (
    <p className="muted" role="status">
      {t('common.loading')}
    </p>
  );
}

export function ErrorAlert({ error }: { error: unknown }) {
  const message = useErrorMessage();
  if (!error) return null;
  return (
    <p className="alert alert-error" role="alert">
      {message(error)}
    </p>
  );
}

export function Notice({ children }: { children: ReactNode }) {
  return (
    <p className="alert alert-info" role="status">
      {children}
    </p>
  );
}

export function PageHeader({ title, subtitle, actions }: { title: string; subtitle?: ReactNode; actions?: ReactNode }) {
  return (
    <header className="page-header">
      <div>
        <h1>{title}</h1>
        {subtitle && <p className="page-subtitle">{subtitle}</p>}
      </div>
      {actions && <div className="page-actions">{actions}</div>}
    </header>
  );
}

/** Initials in a coloured circle; the colour is derived from the name (dark enough for white text, WCAG AA). */
export function Avatar({ name, size = 'md' }: { name: string; size?: 'sm' | 'md' | 'lg' }) {
  const initials = name.split(/\s+/).filter(Boolean).slice(0, 2).map((w) => w[0]?.toUpperCase()).join('');
  const hue = [...name].reduce((h, c) => (h * 31 + c.charCodeAt(0)) % 360, 7);
  return (
    <span className={`avatar avatar-${size}`} style={{ background: `hsl(${hue} 55% 30%)` }} aria-hidden="true">
      {initials || '·'}
    </span>
  );
}

export function Card({ title, children, actions }: { title?: string; children: ReactNode; actions?: ReactNode }) {
  return (
    <section className="card">
      {(title || actions) && (
        <div className="card-header">
          {title && <h2>{title}</h2>}
          {actions}
        </div>
      )}
      {children}
    </section>
  );
}

export function EmptyState({ text }: { text: string }) {
  return (
    <div className="empty">
      <span className="empty-icon"><Icon name="ball" size={28} /></span>
      <p>{text}</p>
    </div>
  );
}

type Status = Schemas['SquadStatus'];

/** Colour plus text, never colour alone (WCAG 2.1 AA, NFR-U2). */
export function StatusBadge({ status }: { status: Status }) {
  const { t } = useTranslation();
  return (
    <span className={`badge badge-${status.toLowerCase()}`}>
      <span className="badge-dot" aria-hidden="true" />
      {t(`availability.status.${status}`)}
    </span>
  );
}

/**
 * Label + control + optional hint. The hint is linked with aria-describedby so it is
 * read by screen readers without becoming part of the label (WCAG 2.1, NFR-U2).
 */
export function Field({ label, children, hint }: { label: string; children: ReactNode; hint?: string }) {
  const id = useId();
  const hintId = `${id}-hint`;
  const control = isValidElement(children)
    ? cloneElement(children as ReactElement<{ id?: string; 'aria-describedby'?: string }>, {
      id, 'aria-describedby': hint ? hintId : undefined,
    })
    : children;
  return (
    <div className="field">
      <label htmlFor={id} className="field-label">{label}</label>
      {control}
      {hint && <span id={hintId} className="field-hint">{hint}</span>}
    </div>
  );
}

/** A figure with its label, for the summaries at the top of a screen. */
export function Stat({ label, value, tone, hint }: {
  label: string; value: ReactNode; tone?: 'ok' | 'warn' | 'danger' | 'neutral'; hint?: string;
}) {
  return (
    <div className={`stat${tone ? ` stat-${tone}` : ''}`}>
      <dt className="stat-label">{label}</dt>
      <dd className="stat-value">{value}</dd>
      {hint && <dd className="stat-hint">{hint}</dd>}
    </div>
  );
}

/** Picker of one of my teams; hidden when there is only one. */
export function TeamSelect({ teams, value, onChange, label }: {
  teams: Schemas['TeamView'][]; value: number | undefined; onChange: (teamId: number) => void; label: string;
}) {
  if (teams.length < 2) return null;
  return (
    <select aria-label={label} value={value ?? ''} onChange={(e) => onChange(Number(e.target.value))}>
      {teams.map((team) => <option key={team.id} value={team.id}>{team.name}</option>)}
    </select>
  );
}
