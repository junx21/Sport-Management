import { useQuery } from '@tanstack/react-query';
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

export function useSquad(teamId: number | undefined) {
  return useQuery({
    queryKey: ['teams', teamId, 'squad'],
    enabled: teamId !== undefined,
    queryFn: () => unwrap(client.GET('/api/teams/{teamId}/squad', { params: { path: { teamId: teamId! } } })),
  });
}
