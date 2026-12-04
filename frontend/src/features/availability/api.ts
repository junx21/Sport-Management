import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { client, unwrap, type Schemas } from '../../api/client';

/** ADR-07: the live count is refreshed by polling every 10 s while the screen is open. */
export const POLL_MS = 10_000;

export function useEventAvailability(eventId: number, poll = false) {
  return useQuery({
    queryKey: ['availability', eventId],
    queryFn: () => unwrap(client.GET('/api/events/{eventId}/availability', { params: { path: { eventId } } })),
    refetchInterval: poll ? POLL_MS : false,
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
