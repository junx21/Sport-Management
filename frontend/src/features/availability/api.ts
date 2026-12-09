import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { client, unwrap, type Schemas } from '../../api/client';

/**
 * ADR-07 (updated after ST-07): the call-up screen polls every 1.5 s so the coach sees a
 * new answer in under 2 s (G3). Polling stops when the tab is hidden
 * (refetchIntervalInBackground: false). Other screens refresh every 10 s.
 */
export const CALLUP_POLL_MS = 1_500;
export const POLL_MS = 10_000;

export function useEventAvailability(eventId: number, poll = false) {
  return useQuery({
    queryKey: ['availability', eventId],
    queryFn: () => unwrap(client.GET('/api/events/{eventId}/availability', { params: { path: { eventId } } })),
    refetchInterval: poll ? POLL_MS : false,
    refetchIntervalInBackground: false,
  });
}

export function useMyAnswers(from: Date, to: Date) {
  return useQuery({
    queryKey: ['availability', 'mine', from.toISOString(), to.toISOString()],
    queryFn: () => unwrap(client.GET('/api/availability/mine', {
      params: { query: { from: from.toISOString(), to: to.toISOString() } },
    })),
  });
}

export function useAnswer(eventId: number) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ playerId, body }: { playerId: number; body: Schemas['AnswerRequest'] }) =>
      unwrap(client.PUT('/api/events/{eventId}/availability/{playerId}', { params: { path: { eventId, playerId } }, body })),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['availability'] }),
  });
}
