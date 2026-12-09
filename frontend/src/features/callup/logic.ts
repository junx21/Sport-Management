import type { Schemas } from '../../api/client';

type BoardPlayer = Schemas['BoardPlayer'];
type Slot = { role: Schemas['SlotRole']; position?: Schemas['Position'] };

/** UC-10: a call-up has between 11 and 18 players. */
export const MIN_PLAYERS = 11;
export const MAX_PLAYERS = 18;

/** UC-10: only available or doubtful players can be selected without an explicit override. */
export const needsOverride = (p: BoardPlayer) => p.availability === 'NOT_AVAILABLE' || p.availability === 'NO_RESPONSE';

/** Client-side check of UC-11 (the server checks it again in the State classes). */
export function lineUpProblems(slots: Map<number, Slot>): string[] {
  const starters = [...slots.values()].filter((s) => s.role === 'STARTER');
  const problems: string[] = [];
  if (starters.length !== 11) problems.push('starters');
  if (starters.filter((s) => s.position === 'GK').length !== 1) problems.push('goalkeeper');
  return problems;
}
