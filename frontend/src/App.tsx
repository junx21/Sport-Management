import { lazy, Suspense } from 'react';
import { Navigate, Route, Routes } from 'react-router';
import { RequireAuth } from './auth/RequireAuth';
import { Layout } from './components/Layout';
import { LoginPage } from './features/auth/LoginPage';
import { Loading } from './components/ui';

/*
 * Code splitting (NFR-P2): only the login page is in the first bundle, every other page is
 * downloaded when it is opened, so the first screen paints sooner on a mobile connection.
 */
const CalendarPage = lazy(() => import('./features/calendar/CalendarPage').then((m) => ({ default: m.CalendarPage })));
const EventDetailPage = lazy(() => import('./features/calendar/EventDetailPage').then((m) => ({ default: m.EventDetailPage })));
const EventFormPage = lazy(() => import('./features/calendar/EventFormPage').then((m) => ({ default: m.EventFormPage })));
const ImportFixturesPage = lazy(() => import('./features/calendar/ImportFixturesPage').then((m) => ({ default: m.ImportFixturesPage })));
const CallUpBuilderPage = lazy(() => import('./features/callup/CallUpBuilderPage').then((m) => ({ default: m.CallUpBuilderPage })));
const MatchesPage = lazy(() => import('./features/matches/MatchesPage').then((m) => ({ default: m.MatchesPage })));
const ChildrenPage = lazy(() => import('./features/children/ChildrenPage').then((m) => ({ default: m.ChildrenPage })));
const ClubPage = lazy(() => import('./features/club/ClubPage').then((m) => ({ default: m.ClubPage })));
const TeamsPage = lazy(() => import('./features/teams/TeamsPage').then((m) => ({ default: m.TeamsPage })));
const TeamMembersPage = lazy(() => import('./features/teams/TeamMembersPage').then((m) => ({ default: m.TeamMembersPage })));
const AbsencesPage = lazy(() => import('./features/availability/AbsencesPage').then((m) => ({ default: m.AbsencesPage })));
const AnnouncementsPage = lazy(() => import('./features/notifications/AnnouncementsPage').then((m) => ({ default: m.AnnouncementsPage })));
const NotificationsPage = lazy(() => import('./features/notifications/NotificationsPage').then((m) => ({ default: m.NotificationsPage })));
const DeliveryStatsPage = lazy(() => import('./features/notifications/DeliveryStatsPage').then((m) => ({ default: m.DeliveryStatsPage })));
const AccountPage = lazy(() => import('./features/account/AccountPage').then((m) => ({ default: m.AccountPage })));
const RegisterPage = lazy(() => import('./features/auth/RegisterPage').then((m) => ({ default: m.RegisterPage })));
const InvitePage = lazy(() => import('./features/auth/InvitePage').then((m) => ({ default: m.InvitePage })));

export function App() {
  return (
    <Suspense fallback={<Loading />}>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/invite/:token" element={<InvitePage />} />
        <Route element={<RequireAuth />}>
          <Route element={<Layout />}>
            <Route path="/calendar" element={<CalendarPage />} />
            <Route path="/events/:eventId" element={<EventDetailPage />} />
            <Route path="/events/:eventId/edit" element={<EventFormPage />} />
            <Route path="/events/:eventId/callup" element={<CallUpBuilderPage />} />
            <Route path="/matches" element={<MatchesPage />} />
            <Route path="/teams" element={<TeamsPage />} />
            <Route path="/club" element={<ClubPage />} />
            <Route path="/children" element={<ChildrenPage />} />
            <Route path="/teams/:teamId/members" element={<TeamMembersPage />} />
            <Route path="/teams/:teamId/announcements" element={<AnnouncementsPage />} />
            <Route path="/teams/:teamId/events/new" element={<EventFormPage />} />
            <Route path="/teams/:teamId/import" element={<ImportFixturesPage />} />
            <Route path="/absences" element={<AbsencesPage />} />
            <Route path="/notifications" element={<NotificationsPage />} />
            <Route path="/notifications/delivery" element={<DeliveryStatsPage />} />
            <Route path="/account" element={<AccountPage />} />
          </Route>
        </Route>
        <Route path="*" element={<Navigate to="/calendar" replace />} />
      </Routes>
    </Suspense>
  );
}
