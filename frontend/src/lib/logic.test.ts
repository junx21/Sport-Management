import { describe, expect, it } from 'vitest';
import { dayKey, isoToLocalInput, localInputToIso, monthGrid } from './dates';
import { lineUpProblems, needsOverride } from '../features/callup/logic';
import { linkPath } from '../features/notifications/linkPath';
import { boardPlayers } from '../test/fixtures';

describe('dates', () => {
  it('builds a Monday-first grid of six weeks', () => {
    const grid = monthGrid(new Date(2026, 11, 1)); // December 2026 starts on Tuesday
    expect(grid).toHaveLength(42);
    expect(grid[0].getDay()).toBe(1);
    expect(grid[1].getDate()).toBe(1);
  });

  it('uses the club time zone for the day of an event', () => {
    expect(dayKey('2026-12-12T23:30:00Z')).toBe('2026-12-13'); // 00:30 in Madrid
  });

  it('converts datetime-local values both ways', () => {
    const iso = localInputToIso('2026-12-12T10:30');
    expect(isoToLocalInput(iso)).toBe('2026-12-12T10:30');
    expect(isoToLocalInput(undefined)).toBe('');
  });
});

describe('call-up rules', () => {
  it('requires an override for not available players and players without answer', () => {
    const [p] = boardPlayers(1);
    expect(needsOverride({ ...p, availability: 'AVAILABLE' })).toBe(false);
    expect(needsOverride({ ...p, availability: 'DOUBTFUL' })).toBe(false);
    expect(needsOverride({ ...p, availability: 'NOT_AVAILABLE' })).toBe(true);
    expect(needsOverride({ ...p, availability: 'NO_RESPONSE' })).toBe(true);
  });

  it('checks eleven starters and exactly one goalkeeper', () => {
    const slots = new Map<number, { role: 'STARTER' | 'SUB'; position?: 'GK' | 'MF' }>();
    for (let i = 1; i <= 11; i++) slots.set(i, { role: 'STARTER', position: i === 1 ? 'GK' : 'MF' });
    expect(lineUpProblems(slots)).toEqual([]);
    slots.set(2, { role: 'STARTER', position: 'GK' });
    expect(lineUpProblems(slots)).toEqual(['goalkeeper']);
    slots.set(3, { role: 'SUB' });
    expect(lineUpProblems(slots)).toEqual(['starters', 'goalkeeper']);
  });
});

describe('notification links', () => {
  it('keeps only the path of the link', () => {
    expect(linkPath('https://sportivo.app/events/42')).toBe('/events/42');
    expect(linkPath(undefined)).toBeNull();
  });
});
