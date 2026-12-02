import { useQuery } from '@tanstack/react-query';
import { client, unwrap } from '../../api/client';

export function useCalendar(from: Date, to: Date, teamId?: number) {
  return useQuery({
    queryKey: ['events', from.toISOString(), to.toISOString(), teamId],
    queryFn: () =>
      unwrap(client.GET('/api/events', {
        params: { query: { from: from.toISOString(), to: to.toISOString(), teamId } },
      })),
  });
}

export function useEvent(eventId: number, enabled = true) {
  return useQuery({
    queryKey: ['event', eventId],
    enabled,
    queryFn: () => unwrap(client.GET('/api/events/{eventId}', { params: { path: { eventId } } })),
  });
}
