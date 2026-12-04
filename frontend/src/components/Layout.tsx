import { NavLink, Outlet, useNavigate } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useQuery } from '@tanstack/react-query';
import { client, unwrap } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { LanguageSwitcher } from './LanguageSwitcher';
import { APP_NAME } from '../lib/brand';

const NAV = [
  { to: '/calendar', key: 'nav.calendar', icon: '📅' },
  { to: '/teams', key: 'nav.teams', icon: '👥' },
  { to: '/absences', key: 'nav.absences', icon: '🩹' },
  { to: '/notifications', key: 'nav.notifications', icon: '🔔' },
  { to: '/account', key: 'nav.account', icon: '⚙️' },
] as const;

export function Layout() {
  const { t } = useTranslation();
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const unread = useQuery({
    queryKey: ['notifications', 'unread'],
    queryFn: () => unwrap(client.GET('/api/notifications/unread-count')),
    refetchInterval: 60_000,
  });
  const count = unread.data?.count ?? 0;

  return (
    <div className="app-shell">
      <a className="skip-link" href="#main">
        {t('nav.skip')}
      </a>
      <header className="topbar">
        <NavLink to="/calendar" className="brand" aria-label={APP_NAME}>
          <span aria-hidden="true">⚽</span> {APP_NAME}
        </NavLink>
        <nav className="main-nav" aria-label={t('nav.main')}>
          {NAV.map((item) => (
            <NavLink key={item.to} to={item.to} className="nav-link">
              <span aria-hidden="true">{item.icon}</span>
              <span className="nav-text">{t(item.key)}</span>
              {item.to === '/notifications' && count > 0 && (
                <span className="nav-badge" aria-label={t('notifications.unread', { count })}>
                  {count}
                </span>
              )}
            </NavLink>
          ))}
        </nav>
        <div className="topbar-user">
          <LanguageSwitcher />
          <span className="user-name">{user?.fullName}</span>
          <button
            type="button"
            className="btn btn-ghost"
            onClick={async () => {
              await logout();
              navigate('/login');
            }}
          >
            {t('auth.logout')}
          </button>
        </div>
      </header>
      <main id="main" className="content">
        <Outlet />
      </main>
    </div>
  );
}
