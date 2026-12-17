import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { client, unwrap, type Schemas } from '../../api/client';
import { CALLUP_POLL_MS, POLL_MS } from '../availability/api';
import { useLiveAvailability } from '../availability/live';

/**
 * The coach sees new answers while building the call-up (ADR-07, G3): pushed by Server-Sent
 * Events, with polling every 1.5 s only while the stream is not connected.
 */
export function useCallUpBoard(eventId: number) {
  const live = useLiveAvailability(eventId, true);
  return useQuery({
    queryKey: ['callup', eventId],
    queryFn: () => unwrap(client.GET('/api/events/{eventId}/callup', { params: { path: { eventId } } })),
    refetchInterval: live ? POLL_MS : CALLUP_POLL_MS,
    refetchIntervalInBackground: false,
  });
}

export function useMyCallUp(eventId: number) {
  return useQuery({
    queryKey: ['callup', eventId, 'mine'],
    queryFn: () => unwrap(client.GET('/api/events/{eventId}/callup/mine', { params: { path: { eventId } } })),
  });
}

export function useCallUpActions(eventId: number) {
  const queryClient = useQueryClient();
  const path = { params: { path: { eventId } } };
  const onSuccess = (board: Schemas['CallUpBoard']) => queryClient.setQueryData(['callup', eventId], board);
  return {
    saveDraft: useMutation({
      mutationFn: (body: Schemas['CallUpRequest']) => unwrap(client.PUT('/api/events/{eventId}/callup', { ...path, body })),
      onSuccess,
    }),
    publish: useMutation({
      mutationFn: (body: Schemas['CallUpRequest']) =>
        unwrap(client.POST('/api/events/{eventId}/callup/publish', { ...path, body })),
      onSuccess,
    }),
    publishLineUp: useMutation({
      mutationFn: (body: Schemas['LineUpRequest']) => unwrap(client.PUT('/api/events/{eventId}/lineup', { ...path, body })),
      onSuccess,
    }),
  };
}
