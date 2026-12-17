import { NavLink, Outlet, useNavigate } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useQuery } from '@tanstack/react-query';
import { client, unwrap, type Schemas } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { LanguageSwitcher } from './LanguageSwitcher';
import { APP_NAME } from '../lib/brand';
import { Icon, type IconName } from './Icon';
import { Avatar } from './ui';

interface NavItem {
  to: string;
  key: string;
  icon: IconName;
  /** Only shown to users with this role. */
  role?: Schemas['Role'];
  /** Personal entries: on phones they live in the top bar, not in the tab bar. */
  personal?: boolean;
}

const NAV: NavItem[] = [
  { to: '/calendar', key: 'nav.calendar', icon: 'calendar' },
  { to: '/matches', key: 'nav.matches', icon: 'trophy' },
  { to: '/teams', key: 'nav.teams', icon: 'users' },
  { to: '/absences', key: 'nav.absences', icon: 'pulse' },
  { to: '/children', key: 'nav.children', icon: 'user', role: 'PARENT' },
  { to: '/club', key: 'nav.club', icon: 'shield', role: 'MANAGER' },
  { to: '/notifications', key: 'nav.notifications', icon: 'bell', personal: true },
  { to: '/account', key: 'nav.account', icon: 'settings', personal: true },
];

/**
 * Sidebar on desktop, icon rail on narrow windows and tablets, top bar + bottom tab bar on
 * phones (NFR-U2). The entries depend on the role: only parents see "Children" and only
 * managers see "Club".
 */
export function Layout() {
  const { t } = useTranslation();
  const { user, logout, hasRole } = useAuth();
  const navigate = useNavigate();
  const unread = useQuery({
    queryKey: ['notifications', 'unread'],
    queryFn: () => unwrap(client.GET('/api/notifications/unread-count')),
    refetchInterval: 60_000,
  });
  const count = unread.data?.count ?? 0;
  const badge = count > 99 ? '99+' : String(count);
  const items = NAV.filter((item) => !item.role || hasRole(item.role));

  async function signOut() {
    await logout();
    navigate('/login');
  }

  const link = (item: NavItem) => (
    <NavLink key={item.to} to={item.to} className={`nav-link${item.personal ? ' nav-personal' : ''}`} title={t(item.key)}>
      <span className="nav-icon">
        <Icon name={item.icon} size={21} />
        {item.to === '/notifications' && count > 0 && (
          <span className="nav-badge" aria-label={t('notifications.unread', { count })}>
            {badge}
          </span>
        )}
      </span>
      <span className="nav-text">{t(item.key)}</span>
    </NavLink>
  );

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
          <div className="nav-group">{items.filter((i) => !i.personal).map(link)}</div>
          <div className="nav-group nav-group-personal">{items.filter((i) => i.personal).map(link)}</div>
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
            <button type="button" className="btn btn-ghost btn-sm" onClick={signOut} title={t('auth.logout')}>
              <Icon name="logout" size={18} />
              <span className="logout-text">{t('auth.logout')}</span>
            </button>
          </div>
        </div>
      </aside>
      <header className="mobile-bar">
        <NavLink to="/calendar" className="brand" aria-hidden="true" tabIndex={-1}>
          <span className="brand-mark"><Icon name="ball" size={20} /></span>
          <span className="brand-name">{APP_NAME}</span>
        </NavLink>
        <div className="mobile-actions">
          <NavLink to="/notifications" className="mobile-action">
            <Icon name="bell" size={22} />
            <span className="sr-only">{t('nav.notifications')}</span>
            {count > 0 && <span className="nav-badge">{badge}</span>}
          </NavLink>
          <NavLink to="/account" className="mobile-action" aria-label={t('nav.account')}>
            <Icon name="settings" size={22} />
          </NavLink>
        </div>
      </header>
      <main id="main" className="content">
        <Outlet />
      </main>
    </div>
  );
}
