import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import type { Schemas } from '../../api/client';
import { ErrorAlert, StatusBadge } from '../../components/ui';
import { useAnswer } from './api';

const REASONS: Schemas['ReasonCategory'][] = ['MEDICAL', 'WORK', 'STUDIES', 'PERSONAL', 'HOLIDAY'];

/**
 * UC-08 Answer availability. One tap for "available" or "doubtful" (NFR-U1: at most two
 * taps from a notification); "not available" asks for the mandatory reason.
 */
export function AvailabilityButtons({ eventId, answer, open }: { eventId: number; answer: Schemas['PlayerAnswer']; open: boolean }) {
  const { t } = useTranslation();
  const mutation = useAnswer(eventId);
  const [askReason, setAskReason] = useState(false);
  const [reason, setReason] = useState<Schemas['ReasonCategory']>('PERSONAL');
  const [note, setNote] = useState('');
  const send = (body: Schemas['AnswerRequest']) =>
    mutation.mutate({ playerId: answer.playerId, body }, { onSuccess: () => setAskReason(false) });

  return (
    <div className="answer-panel" data-testid={`answer-${answer.playerId}`}>
      <div className="answer-head">
        <strong>{answer.playerName}</strong>
        <StatusBadge status={answer.status} />
        {answer.fromAbsence && <span className="muted small">{t('availability.fromAbsence')}</span>}
      </div>
      {open ? (
        <div className="answer-buttons" role="group" aria-label={t('availability.answerFor', { name: answer.playerName })}>
          <button type="button" className="btn btn-available" aria-pressed={answer.status === 'AVAILABLE'}
            disabled={mutation.isPending} onClick={() => send({ status: 'AVAILABLE' })}>
            {t('availability.status.AVAILABLE')}
          </button>
          <button type="button" className="btn btn-doubtful" aria-pressed={answer.status === 'DOUBTFUL'}
            disabled={mutation.isPending} onClick={() => send({ status: 'DOUBTFUL' })}>
            {t('availability.status.DOUBTFUL')}
          </button>
          <button type="button" className="btn btn-not-available" aria-pressed={answer.status === 'NOT_AVAILABLE'}
            disabled={mutation.isPending} onClick={() => setAskReason(true)}>
            {t('availability.status.NOT_AVAILABLE')}
          </button>
        </div>
      ) : (
        <p className="muted small">{t('availability.closed')}</p>
      )}
      {askReason && open && (
        <form className="reason-form" onSubmit={(e) => {
          e.preventDefault();
          send({ status: 'NOT_AVAILABLE', reasonCategory: reason, reasonNote: note || undefined });
        }}>
          <label className="field">
            <span className="field-label">{t('availability.reason')}</span>
            <select value={reason} onChange={(e) => setReason(e.target.value as Schemas['ReasonCategory'])}>
              {REASONS.map((r) => <option key={r} value={r}>{t(`availability.reasons.${r}`)}</option>)}
            </select>
          </label>
          <label className="field">
            <span className="field-label">{t('availability.note')}</span>
            <input maxLength={500} value={note} onChange={(e) => setNote(e.target.value)} />
          </label>
          {reason === 'MEDICAL' && <p className="muted small">{t('availability.medicalPrivacy')}</p>}
          <button className="btn btn-primary" disabled={mutation.isPending}>{t('common.confirm')}</button>
        </form>
      )}
      <ErrorAlert error={mutation.error} />
    </div>
  );
}
