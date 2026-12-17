import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import type { UseMutationResult } from '@tanstack/react-query';
import type { Schemas } from '../../api/client';
import { Card, ErrorAlert, Notice } from '../../components/ui';
import { lineUpProblems } from './logic';

type Slot = { role: Schemas['SlotRole']; position?: Schemas['Position'] };
const FORMATIONS = ['4-4-2', '4-3-3', '4-2-3-1', '3-5-2', '5-3-2', '3-4-3'];
const POSITIONS: Schemas['Position'][] = ['GK', 'DF', 'MF', 'FW'];

/** UC-11 Build and publish line-up: exactly 11 starters and one goalkeeper, only called-up players. */
export function LineUpEditor({ board, mutation }: {
  board: Schemas['CallUpBoard'];
  mutation: UseMutationResult<Schemas['CallUpBoard'], Error, Schemas['LineUpRequest']>;
}) {
  const { t } = useTranslation();
  const calledUp = board.players.filter((p) => p.selected);
  const [formation, setFormation] = useState(board.formation ?? '4-3-3');
  const [slots, setSlots] = useState<Map<number, Slot>>(() => new Map(calledUp.map((p) => [p.playerId, {
    role: p.lineUpRole ?? 'SUB',
    position: p.lineUpPosition ?? p.preferredPosition,
  }])));
  const problems = lineUpProblems(slots);
  const starters = [...slots.values()].filter((s) => s.role === 'STARTER').length;

  const update = (id: number, patch: Partial<Slot>) =>
    setSlots((prev) => new Map(prev).set(id, { ...prev.get(id)!, ...patch }));

  return (
    <Card title={t('lineup.title')} actions={<span className={`pill ${problems.length ? 'pill-warn' : 'pill-ok'}`}>{t('lineup.starters', { count: starters })}</span>}>
      <label className="field inline">
        <span className="field-label">{t('callup.formation')}</span>
        <select value={formation} onChange={(e) => setFormation(e.target.value)}>
          {FORMATIONS.map((f) => <option key={f}>{f}</option>)}
        </select>
      </label>
      <div className="table-wrap">
        <table>
          <thead><tr><th>{t('lineup.player')}</th><th>{t('lineup.role')}</th><th>{t('lineup.position')}</th></tr></thead>
          <tbody>
            {calledUp.map((p) => {
              const slot = slots.get(p.playerId)!;
              return (
                <tr key={p.playerId}>
                  <td>{p.name}</td>
                  <td>
                    <select aria-label={t('lineup.roleOf', { name: p.name })} value={slot.role}
                      onChange={(e) => update(p.playerId, { role: e.target.value as Slot['role'] })}>
                      <option value="STARTER">{t('callup.roles.STARTER')}</option>
                      <option value="SUB">{t('callup.roles.SUB')}</option>
                    </select>
                  </td>
                  <td>
                    <select aria-label={t('lineup.positionOf', { name: p.name })} value={slot.position ?? ''}
                      onChange={(e) => update(p.playerId, { position: (e.target.value || undefined) as Slot['position'] })}>
                      <option value="">—</option>
                      {POSITIONS.map((pos) => <option key={pos} value={pos}>{t(`positions.${pos}`)}</option>)}
                    </select>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
      {problems.map((p) => <p key={p} className="muted small">{t(`lineup.problems.${p}`)}</p>)}
      <ErrorAlert error={mutation.error} />
      {mutation.isSuccess && <Notice>{t('lineup.publishedOk')}</Notice>}
      <button type="button" className="btn btn-primary" disabled={problems.length > 0 || mutation.isPending}
        onClick={() => mutation.mutate({
          formation,
          slots: [...slots].map(([playerId, s]) => ({
            playerId, role: s.role, position: s.role === 'STARTER' ? s.position : undefined,
          })),
        })}>
        {t('lineup.publish')}
      </button>
    </Card>
  );
}
