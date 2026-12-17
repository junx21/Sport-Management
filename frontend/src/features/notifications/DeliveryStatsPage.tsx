import { useState } from 'react';
import { Link } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useQuery } from '@tanstack/react-query';
import { client, unwrap } from '../../api/client';
import { EmptyState, ErrorAlert, Loading, PageHeader } from '../../components/ui';
import { Icon } from '../../components/Icon';
import { formatDate } from '../../lib/dates';

const PERIODS = [7, 14, 30] as const;

const percent = (rate: number | null | undefined) =>
  rate === null || rate === undefined ? '–' : `${(rate * 100).toFixed(1)} %`;

/** G5: delivery rate of the notifications per channel, for club managers. */
export function DeliveryStatsPage() {
  const { t } = useTranslation();
  const [days, setDays] = useState<number>(14);
  const { data, error, isLoading } = useQuery({
    queryKey: ['delivery-stats', days],
    queryFn: () => unwrap(client.GET('/api/notifications/delivery-stats', { params: { query: { days } } })),
  });

  return (
    <>
      <PageHeader
        title={t('delivery.title')}
        subtitle={t('delivery.subtitle', { target: percent(data?.target ?? 0.99) })}
        actions={<Link className="btn" to="/notifications"><Icon name="chevronLeft" size={18} />{t('common.back')}</Link>}
      />
      <div className="segmented" role="group" aria-label={t('delivery.period')}>
        {PERIODS.map((p) => (
          <button key={p} type="button" aria-pressed={days === p} onClick={() => setDays(p)}>
            {t('delivery.lastDays', { count: p })}
          </button>
        ))}
      </div>
      <div style={{ height: '1rem' }} />
      {isLoading && <Loading />}
      <ErrorAlert error={error} />
      {data && data.channels.length === 0 && <EmptyState text={t('delivery.empty')} />}
      {data && data.channels.length > 0 && (
        <>
          <div className="grid-2">
            {data.channels.map((c) => (
              <section key={c.channel} className="card">
                <div className="card-header">
                  <h2>{t(`delivery.channels.${c.channel}`, { defaultValue: c.channel })}</h2>
                  <span className={`badge ${c.meetsTarget ? 'pill-ok' : 'pill-warn'}`}>
                    <span className="badge-dot" />{c.meetsTarget ? t('delivery.meets') : t('delivery.below')}
                  </span>
                </div>
                <p className="delivery-rate">{percent(c.rate)}</p>
                <p className="muted">{t('delivery.counts', { delivered: c.delivered, failed: c.failed })}</p>
              </section>
            ))}
          </div>
          <section className="card">
            <h2>{t('delivery.byDay')}</h2>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>{t('delivery.day')}</th><th>{t('delivery.channel')}</th>
                    <th>{t('delivery.delivered')}</th><th>{t('delivery.failed')}</th>
                  </tr>
                </thead>
                <tbody>
                  {data.days.map((d) => (
                    <tr key={`${d.day}-${d.channel}`} className={d.failed > 0 ? 'row-error' : undefined}>
                      <td>{formatDate(d.day)}</td>
                      <td>{t(`delivery.channels.${d.channel}`, { defaultValue: d.channel })}</td>
                      <td>{d.delivered}</td><td>{d.failed}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        </>
      )}
    </>
  );
}
