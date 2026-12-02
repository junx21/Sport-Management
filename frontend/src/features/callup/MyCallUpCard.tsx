import { useTranslation } from 'react-i18next';
import { Card, Loading } from '../../components/ui';
import { formatDateTime } from '../../lib/dates';
import { useMyCallUp } from './api';

/** UC-12 Consult my call-up (the player, or the parent for each child). */
export function MyCallUpCard({ eventId }: { eventId: number }) {
  const { t } = useTranslation();
  const query = useMyCallUp(eventId);
  if (query.isLoading) return <Card title={t('callup.mine')}><Loading /></Card>;
  const data = query.data;
  if (!data || data.players.length === 0) return null;
  return (
    <Card title={t('callup.mine')}>
      {!data.published ? (
        <p className="muted">{t('callup.notPublished')}</p>
      ) : (
        <>
          {data.status === 'CANCELLED' && <p className="alert alert-error">{t('callup.cancelled')}</p>}
          <ul className="player-list">
            {data.players.map((p) => (
              <li key={p.playerId}>
                <span>{p.name}</span>
                <strong className={p.calledUp ? 'text-ok' : 'text-muted'}>
                  {p.calledUp
                    ? p.role ? t(`callup.roles.${p.role}`) + (p.position ? ` · ${t(`positions.${p.position}`)}` : '') : t('callup.calledUp')
                    : t('callup.notCalledUp')}
                </strong>
              </li>
            ))}
          </ul>
          {data.meetingPoint && (
            <p>{t('callup.meeting', { place: data.meetingPoint, time: formatDateTime(data.meetingTime) })}</p>
          )}
          {data.formation && <p className="muted">{t('callup.formation')}: {data.formation}</p>}
        </>
      )}
    </Card>
  );
}
