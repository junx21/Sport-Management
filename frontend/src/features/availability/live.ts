import { useEffect, useState } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { API_BASE_URL } from '../../api/client';
import { tokenStore } from '../../auth/tokenStore';

const RETRY_MS = 5_000;

/** Splits a Server-Sent Events buffer into complete messages; returns the event names and the rest. */
export function parseSse(buffer: string): { events: string[]; rest: string } {
  const blocks = buffer.split('\n\n');
  const rest = blocks.pop() ?? '';
  const events = blocks
    .map((block) => block.split('\n').find((line) => line.startsWith('event:'))?.slice('event:'.length).trim())
    .filter((name): name is string => !!name);
  return { events, rest };
}

/**
 * ADR-07 (amended): follows the live counts of an event with Server-Sent Events. It uses fetch
 * instead of EventSource so the token travels in the Authorization header and never in the URL.
 * On every "availability" message the counts and the call-up board are reloaded. Returns true
 * while connected; when it is false the screens keep polling as before.
 */
export function useLiveAvailability(eventId: number, enabled: boolean): boolean {
  const queryClient = useQueryClient();
  const [connected, setConnected] = useState(false);

  useEffect(() => {
    if (!enabled || typeof ReadableStream === 'undefined') return undefined;
    const controller = new AbortController();
    let retry: ReturnType<typeof setTimeout> | undefined;

    const connect = async () => {
      try {
        const res = await fetch(`${API_BASE_URL}/api/events/${eventId}/availability/stream`, {
          headers: { Accept: 'text/event-stream', Authorization: `Bearer ${tokenStore.accessToken() ?? ''}` },
          signal: controller.signal,
        });
        if (!res.ok || !res.body) throw new Error(`stream ${res.status}`);
        setConnected(true);
        const reader = res.body.pipeThrough(new TextDecoderStream()).getReader();
        let buffer = '';
        for (;;) {
          const { value, done } = await reader.read();
          if (done) break;
          const parsed = parseSse(buffer + value);
          buffer = parsed.rest;
          if (parsed.events.includes('availability')) {
            void queryClient.invalidateQueries({ queryKey: ['availability', eventId] });
            void queryClient.invalidateQueries({ queryKey: ['callup', eventId] });
          }
        }
      } catch {
        // network error, expired token or closed connection: polling covers the gap
      }
      setConnected(false);
      if (!controller.signal.aborted) retry = setTimeout(() => void connect(), RETRY_MS);
    };

    void connect();
    return () => {
      controller.abort();
      clearTimeout(retry);
      setConnected(false);
    };
  }, [eventId, enabled, queryClient]);

  return connected;
}
