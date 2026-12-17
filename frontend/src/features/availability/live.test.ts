import { describe, expect, it } from 'vitest';
import { parseSse } from './live';

describe('parseSse (ADR-07)', () => {
  it('returns the names of complete messages and keeps the incomplete rest', () => {
    const { events, rest } = parseSse('event:ready\ndata:42\n\n:ping\n\nevent:availability\ndata:{"eventId":42}\n\nevent:avail');
    expect(events).toEqual(['ready', 'availability']);
    expect(rest).toBe('event:avail');
  });

  it('a message split across two chunks is read once it is complete', () => {
    const first = parseSse('event:availab');
    expect(first.events).toEqual([]);
    expect(parseSse(`${first.rest}ility\ndata:{}\n\n`).events).toEqual(['availability']);
  });
});
