import type { Schemas } from '../../api/client';

type EventView = Schemas['EventView'];

export type Outcome = 'W' | 'D' | 'L';

export interface SeasonStats {
  played: number;
  won: number;
  drawn: number;
  lost: number;
  goalsFor: number;
  goalsAgainst: number;
  /** Outcome of the last five matches with a result, the most recent last. */
  form: Outcome[];
  /** Matches still to be played, the next one first. */
  upcoming: EventView[];
  /** Matches already played, the most recent first. Some may have no result yet. */
  results: EventView[];
  /** Played matches whose result the coach has not recorded. */
  withoutResult: number;
}

export function hasResult(e: EventView): e is EventView & { goalsFor: number; goalsAgainst: number } {
  return e.goalsFor !== undefined && e.goalsAgainst !== undefined;
}

/** Win, draw or loss from the point of view of the team; null while there is no result. */
export function outcomeOf(e: EventView): Outcome | null {
  if (!hasResult(e)) return null;
  if (e.goalsFor > e.goalsAgainst) return 'W';
  return e.goalsFor === e.goalsAgainst ? 'D' : 'L';
}

/** Season summary of a team from its events. Trainings and cancelled matches do not count. */
export function seasonStats(events: EventView[], now: Date = new Date()): SeasonStats {
  const matches = events
    .filter((e) => e.type === 'MATCH' && e.status !== 'CANCELLED')
    .sort((a, b) => a.startsAt.localeCompare(b.startsAt));
  const upcoming = matches.filter((e) => new Date(e.startsAt) > now);
  const past = matches.filter((e) => new Date(e.startsAt) <= now);
  const scored = past.filter(hasResult);
  const count = (o: Outcome) => scored.filter((e) => outcomeOf(e) === o).length;
  return {
    played: scored.length,
    won: count('W'),
    drawn: count('D'),
    lost: count('L'),
    goalsFor: scored.reduce((sum, e) => sum + e.goalsFor, 0),
    goalsAgainst: scored.reduce((sum, e) => sum + e.goalsAgainst, 0),
    form: scored.slice(-5).map((e) => outcomeOf(e)!),
    upcoming,
    results: [...past].reverse(),
    withoutResult: past.length - scored.length,
  };
}

/** The season of the team as a range the calendar endpoint accepts (at most 400 days). */
export function seasonRange(team: Schemas['TeamView'] | undefined): { from: Date; to: Date } {
  if (!team) {
    const today = new Date();
    return { from: new Date(today.getFullYear(), today.getMonth() - 6, 1), to: new Date(today.getFullYear(), today.getMonth() + 6, 1) };
  }
  const from = new Date(`${team.seasonStart}T00:00:00`);
  const end = new Date(`${team.seasonEnd}T00:00:00`);
  end.setDate(end.getDate() + 1);
  const limit = new Date(from.getTime() + 399 * 86_400_000);
  return { from, to: end < limit ? end : limit };
}
