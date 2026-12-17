import type { Schemas } from '../api/client';

const future = (days: number) => new Date(Date.now() + days * 86_400_000).toISOString();

export const TEAM: Schemas['TeamView'] = {
  id: 10, clubId: 1, clubName: 'CD Test', seasonId: 1, seasonLabel: '2026/27', seasonStart: '2026-08-01',
  seasonEnd: '2027-06-30', name: 'Infantil A', category: 'U14',
};

export const MATCH: Schemas['EventView'] = {
  id: 100, teamId: 10, teamName: 'Infantil A', type: 'MATCH', startsAt: future(5), endsAt: future(5.1),
  venue: 'Campo Norte', availabilityDeadline: future(3), status: 'SCHEDULED', opponent: 'CF Rival', homeAway: 'HOME',
};

export const STAFF: Schemas['StaffView'][] = [{ userId: 1, fullName: 'Carla Coach', email: 'coach@test.com', role: 'COACH' }];

export function boardPlayers(n: number, availability: Schemas['SquadStatus'] = 'AVAILABLE'): Schemas['BoardPlayer'][] {
  return Array.from({ length: n }, (_, i) => ({
    playerId: i + 1, name: `Player ${i + 1}`, shirtNumber: i + 1, availability, selected: false, overrideConfirmed: false,
  }));
}
