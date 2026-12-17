import { useTranslation } from 'react-i18next';
import type { Schemas } from '../../api/client';
import { StatusBadge } from '../../components/ui';

/** The coach's live count (G3) with the list of the squad. */
export function AvailabilityBoard({ data }: { data: Schemas['EventAvailability'] }) {
  const { t } = useTranslation();
  const c = data.counts;
  const total = Math.max(c.available + c.doubtful + c.notAvailable + c.noResponse, 1);
  const pct = (n: number) => `${(n / total) * 100}%`;
  return (
    <>
      <div className="stack-bar" aria-hidden="true">
        <span className="seg seg-available" style={{ width: pct(c.available) }} />
        <span className="seg seg-doubtful" style={{ width: pct(c.doubtful) }} />
        <span className="seg seg-not-available" style={{ width: pct(c.notAvailable) }} />
        <span className="seg seg-no-response" style={{ width: pct(c.noResponse) }} />
      </div>
      <div className="counts" aria-live="polite">
        <span className="count count-available">{t('availability.counts.available', { count: c.available })}</span>
        <span className="count count-doubtful">{t('availability.counts.doubtful', { count: c.doubtful })}</span>
        <span className="count count-not-available">{t('availability.counts.notAvailable', { count: c.notAvailable })}</span>
        <span className="count count-no-response">{t('availability.counts.noResponse', { count: c.noResponse })}</span>
      </div>
      {data.fullList && (
        <ul className="player-list">
          {data.players.map((p) => (
            <li key={p.playerId}>
              <span className="player-cell">
                <span className="shirt" aria-hidden="true">{p.shirtNumber ?? '–'}</span>
                <span>{p.shirtNumber ? `${p.shirtNumber}. ` : ''}{p.playerName}</span>
              </span>
              <span className="player-status">
                {p.reasonCategory && <span className="muted small">{t(`availability.reasons.${p.reasonCategory}`)}{p.reasonNote ? `: ${p.reasonNote}` : ''}</span>}
                <StatusBadge status={p.status} />
              </span>
            </li>
          ))}
        </ul>
      )}
    </>
  );
}
