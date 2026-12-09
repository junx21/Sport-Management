import { NavLink, Outlet, useNavigate } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useQuery } from '@tanstack/react-query';
import { client, unwrap } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { LanguageSwitcher } from './LanguageSwitcher';
import { APP_NAME } from '../lib/brand';
import { Icon, type IconName } from './Icon';
import { Avatar } from './ui';

const NAV: { to: string; key: string; icon: IconName }[] = [
  { to: '/calendar', key: 'nav.calendar', icon: 'calendar' },
  { to: '/teams', key: 'nav.teams', icon: 'users' },
  { to: '/absences', key: 'nav.absences', icon: 'pulse' },
  { to: '/notifications', key: 'nav.notifications', icon: 'bell' },
  { to: '/account', key: 'nav.account', icon: 'settings' },
];

/** Sidebar on desktop, top bar + bottom tab bar on phones (NFR-U2). */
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

  async function signOut() {
    await logout();
    navigate('/login');
  }

  return (
    <div className="app-shell">
      <a className="skip-link" href="#main">
        {t('nav.skip')}
      </a>
      <aside className="sidebar">
        <NavLink to="/calendar" className="brand" aria-label={APP_NAME}>
          <span className="brand-mark"><Icon name="ball" size={22} /></span>
          <span className="brand-name">{APP_NAME}</span>
        </NavLink>
        <nav className="main-nav" aria-label={t('nav.main')}>
          {NAV.map((item) => (
            <NavLink key={item.to} to={item.to} className="nav-link">
              <span className="nav-icon">
                <Icon name={item.icon} size={22} />
                {item.to === '/notifications' && count > 0 && (
                  <span className="nav-badge" aria-label={t('notifications.unread', { count })}>
                    {count > 99 ? '99+' : count}
                  </span>
                )}
              </span>
              <span className="nav-text">{t(item.key)}</span>
            </NavLink>
          ))}
        </nav>
        <div className="sidebar-footer">
          <div className="user-chip">
            <Avatar name={user?.fullName ?? ''} />
            <span className="user-meta">
              <span className="user-name">{user?.fullName}</span>
              <span className="user-email">{user?.email}</span>
            </span>
          </div>
          <div className="sidebar-actions">
            <LanguageSwitcher />
            <button type="button" className="btn btn-ghost btn-sm" onClick={signOut}>
              <Icon name="logout" size={18} />
              {t('auth.logout')}
            </button>
          </div>
        </div>
      </aside>
      <header className="mobile-bar">
        <NavLink to="/calendar" className="brand" aria-hidden="true" tabIndex={-1}>
          <span className="brand-mark"><Icon name="ball" size={20} /></span>
          <span className="brand-name">{APP_NAME}</span>
        </NavLink>
      </header>
      <main id="main" className="content">
        <Outlet />
      </main>
    </div>
  );
}
