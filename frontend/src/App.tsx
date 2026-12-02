import { Navigate, Route, Routes } from 'react-router';
import { RequireAuth } from './auth/RequireAuth';
import { Layout } from './components/Layout';
import { LoginPage } from './features/auth/LoginPage';
import { RegisterPage } from './features/auth/RegisterPage';
import { InvitePage } from './features/auth/InvitePage';
import { CalendarPage } from './features/calendar/CalendarPage';
import { EventDetailPage } from './features/calendar/EventDetailPage';
import { EventFormPage } from './features/calendar/EventFormPage';
import { ImportFixturesPage } from './features/calendar/ImportFixturesPage';
import { CallUpBuilderPage } from './features/callup/CallUpBuilderPage';
import { TeamsPage } from './features/teams/TeamsPage';
import { TeamMembersPage } from './features/teams/TeamMembersPage';
import { AbsencesPage } from './features/availability/AbsencesPage';
import { AnnouncementsPage } from './features/notifications/AnnouncementsPage';
import { NotificationsPage } from './features/notifications/NotificationsPage';
import { AccountPage } from './features/account/AccountPage';

export function App() {
  return (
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
          <Route path="/teams" element={<TeamsPage />} />
          <Route path="/teams/:teamId/members" element={<TeamMembersPage />} />
          <Route path="/teams/:teamId/announcements" element={<AnnouncementsPage />} />
          <Route path="/teams/:teamId/events/new" element={<EventFormPage />} />
          <Route path="/teams/:teamId/import" element={<ImportFixturesPage />} />
          <Route path="/absences" element={<AbsencesPage />} />
          <Route path="/notifications" element={<NotificationsPage />} />
          <Route path="/account" element={<AccountPage />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/calendar" replace />} />
    </Routes>
  );
}
