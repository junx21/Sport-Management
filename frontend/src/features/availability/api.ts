import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { client, unwrap, type Schemas } from '../../api/client';
import { useLiveAvailability } from './live';

/**
 * ADR-07 (amended twice): new answers arrive through Server-Sent Events (live.ts) and the
 * screens reload at once. Polling stays as a fallback: every 1.5 s on the call-up screen
 * while the stream is not connected (the fix of ST-07 for G3, < 2 s), and every 10 s
 * otherwise. Polling stops when the tab is hidden (refetchIntervalInBackground: false).
 */
export const CALLUP_POLL_MS = 1_500;
export const POLL_MS = 10_000;

export function useEventAvailability(eventId: number, poll = false) {
  const live = useLiveAvailability(eventId, poll);
  return useQuery({
    queryKey: ['availability', eventId],
    queryFn: () => unwrap(client.GET('/api/events/{eventId}/availability', { params: { path: { eventId } } })),
    refetchInterval: poll && !live ? POLL_MS : false,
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
