import { useState, type FormEvent } from 'react';
import { useTranslation } from 'react-i18next';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { client, unwrap, type Schemas } from '../../api/client';
import { ErrorAlert } from '../../components/ui';

/** The coach records (or corrects) the final score of a played match. */
export function ResultForm({ event, onDone }: { event: Schemas['EventView']; onDone?: () => void }) {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const [goalsFor, setGoalsFor] = useState(String(event.goalsFor ?? ''));
  const [goalsAgainst, setGoalsAgainst] = useState(String(event.goalsAgainst ?? ''));
  const save = useMutation({
    mutationFn: () => unwrap(client.PUT('/api/events/{eventId}/result', {
      params: { path: { eventId: event.id } },
      body: { goalsFor: Number(goalsFor), goalsAgainst: Number(goalsAgainst) },
    })),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['events'] }),
        queryClient.invalidateQueries({ queryKey: ['event', event.id] }),
      ]);
      onDone?.();
    },
  });

  function submit(e: FormEvent) {
    e.preventDefault();
    save.mutate();
  }

  return (
    <form className="result-form" onSubmit={submit}>
      <label className="result-side">
        <span>{event.teamName}</span>
        <input type="number" inputMode="numeric" required min={0} max={99} value={goalsFor}
          aria-label={t('matches.goalsOf', { team: event.teamName })} onChange={(e) => setGoalsFor(e.target.value)} />
      </label>
      <span className="result-dash" aria-hidden="true">–</span>
      <label className="result-side">
        <input type="number" inputMode="numeric" required min={0} max={99} value={goalsAgainst}
          aria-label={t('matches.goalsOf', { team: event.opponent })} onChange={(e) => setGoalsAgainst(e.target.value)} />
        <span>{event.opponent}</span>
      </label>
      <div className="actions">
        <button className="btn btn-primary btn-sm" disabled={save.isPending}>{t('matches.saveResult')}</button>
        {onDone && <button type="button" className="btn btn-ghost btn-sm" onClick={onDone}>{t('common.cancel')}</button>}
      </div>
      <ErrorAlert error={save.error} />
    </form>
  );
}
