import { useQueries, useQuery } from '@tanstack/react-query';
import { client, unwrap } from '../../api/client';
import { useAuth } from '../../auth/AuthContext';

export function useMyTeams() {
  return useQuery({ queryKey: ['teams', 'mine'], queryFn: () => unwrap(client.GET('/api/teams/mine')) });
}

export function useStaff(teamId: number | undefined) {
  return useQuery({
    queryKey: ['teams', teamId, 'staff'],
    enabled: teamId !== undefined,
    queryFn: () => unwrap(client.GET('/api/teams/{teamId}/staff', { params: { path: { teamId: teamId! } } })),
  });
}

/** True if the current user is coach or assistant of the team. */
export function useIsStaff(teamId: number | undefined): boolean {
  const { user } = useAuth();
  const staff = useStaff(teamId);
  return !!user && !!staff.data?.some((s) => s.userId === user.id);
}

/** Teams where the current user is coach or assistant. Members that are not coaches make no request. */
export function useStaffTeams() {
  const { user, hasRole } = useAuth();
  const teams = useMyTeams();
  const candidates = hasRole('COACH') ? teams.data ?? [] : [];
  const staff = useQueries({
    queries: candidates.map((team) => ({
      queryKey: ['teams', team.id, 'staff'],
      queryFn: () => unwrap(client.GET('/api/teams/{teamId}/staff', { params: { path: { teamId: team.id } } })),
    })),
  });
  return candidates.filter((_, i) => staff[i]?.data?.some((s) => s.userId === user?.id));
}

export function useSquad(teamId: number | undefined) {
  return useQuery({
    queryKey: ['teams', teamId, 'squad'],
    enabled: teamId !== undefined,
    queryFn: () => unwrap(client.GET('/api/teams/{teamId}/squad', { params: { path: { teamId: teamId! } } })),
  });
}
