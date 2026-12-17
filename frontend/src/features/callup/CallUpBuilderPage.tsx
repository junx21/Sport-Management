import { useMemo, useState } from 'react';
import { Link, useParams } from 'react-router';
import { useTranslation } from 'react-i18next';
import type { Schemas } from '../../api/client';
import { Card, ErrorAlert, Field, Loading, Notice, PageHeader, StatusBadge } from '../../components/ui';
import { formatDateTime, isoToLocalInput, localInputToIso } from '../../lib/dates';
import { useCallUpActions, useCallUpBoard } from './api';
import { LineUpEditor } from './LineUpEditor';
import { Icon } from '../../components/Icon';
import { MAX_PLAYERS, MIN_PLAYERS, needsOverride } from './logic';

type BoardPlayer = Schemas['BoardPlayer'];
type Status = Schemas['SquadStatus'];

const GROUPS: Status[] = ['AVAILABLE', 'DOUBTFUL', 'NOT_AVAILABLE', 'NO_RESPONSE'];

/** UC-10 Build and publish call-up, then UC-11 line-up. */
export function CallUpBuilderPage() {
  const eventId = Number(useParams().eventId);
  const board = useCallUpBoard(eventId);
  // the mutations live here so their result survives when the form is created again
  const actions = useCallUpActions(eventId);
  if (board.isLoading) return <Loading />;
  if (!board.data) return <ErrorAlert error={board.error} />;
  const data = board.data;
  // the form is created again only when a new version is saved, not on every poll
  return <CallUpBuilder key={`${data.callUpId}-${data.version}-${data.status}`} eventId={eventId} data={data} actions={actions} />;
}

function CallUpBuilder({ eventId, data, actions }: {
  eventId: number;
  data: Schemas['CallUpBoard'];
  actions: ReturnType<typeof useCallUpActions>;
}) {
  const { t } = useTranslation();
  const [selected, setSelected] = useState<Map<number, boolean>>(
    () => new Map(data.players.filter((p) => p.selected).map((p) => [p.playerId, p.overrideConfirmed])),
  );
  const [meetingPoint, setMeetingPoint] = useState(data.meetingPoint ?? '');
  const [meetingTime, setMeetingTime] = useState(isoToLocalInput(data.meetingTime));

  const groups = useMemo(() => GROUPS.map((status) => ({
    status, players: data.players.filter((p) => p.availability === status),
  })), [data]);

  const status = data.status;
  const editable = !status || status === 'DRAFT' || status === 'PUBLISHED';
  const count = selected.size;
  const sizeOk = count >= MIN_PLAYERS && count <= MAX_PLAYERS;

  function toggle(p: BoardPlayer) {
    const next = new Map(selected);
    if (next.has(p.playerId)) {
      next.delete(p.playerId);
    } else {
      if (needsOverride(p) && !globalThis.confirm(t('callup.confirmOverride', { name: p.name }))) return;
      next.set(p.playerId, needsOverride(p));
    }
    setSelected(next);
  }

  const request = (): Schemas['CallUpRequest'] => ({
    players: [...selected].map(([playerId, override]) => ({ playerId, override })),
    meetingPoint: meetingPoint || undefined,
    meetingTime: meetingTime ? localInputToIso(meetingTime) : undefined,
    // IT-10: the server rejects the save if somebody else saved a newer version
    version: data.version,
  });

  return (
    <>
      <PageHeader
        title={t('callup.title')}
        subtitle={<>
          {t('callup.kickOff', { time: formatDateTime(data.kickOff) })}
          <span className={`status-pill status-${(status ?? 'NEW').toLowerCase()}`}>{t(`callup.statuses.${status ?? 'NEW'}`)}</span>
        </>}
        actions={<Link className="btn" to={`/events/${eventId}`}><Icon name="chevronLeft" size={18} />{t('common.back')}</Link>}
      />
      <div className="progress-card" aria-hidden="true">
        <div className="progress-track">
          <span className={`progress-fill${sizeOk ? ' ok' : ''}`} style={{ width: `${Math.min(count / MAX_PLAYERS, 1) * 100}%` }} />
          <span className="progress-min" style={{ left: `${(MIN_PLAYERS / MAX_PLAYERS) * 100}%` }} />
        </div>
      </div>
      {status === 'CANCELLED' && <p className="alert alert-error">{t('callup.cancelled')}</p>}
      <div className="grid-2">
        <Card title={t('callup.squad')} actions={<span className={`pill ${sizeOk ? 'pill-ok' : 'pill-warn'}`}>{t('callup.selected', { count, min: MIN_PLAYERS, max: MAX_PLAYERS })}</span>}>
          {groups.map((g) => g.players.length > 0 && (
            <fieldset key={g.status} className="group" disabled={!editable}>
              <legend><StatusBadge status={g.status} /> ({g.players.length})</legend>
              {g.players.map((p) => (
                <label key={p.playerId} className={`player-check${selected.has(p.playerId) ? ' is-selected' : ''}`}>
                  <input type="checkbox" checked={selected.has(p.playerId)} onChange={() => toggle(p)} />
                  <span className="player-name">{p.shirtNumber ? `${p.shirtNumber}. ` : ''}{p.name}</span>
                  {selected.get(p.playerId) && <span className="pill pill-warn">{t('callup.override')}</span>}
                </label>
              ))}
            </fieldset>
          ))}
        </Card>
        <Card title={t('callup.meetingTitle')}>
          <div className="form">
            <Field label={t('callup.meetingPoint')}>
              <input maxLength={150} value={meetingPoint} disabled={!editable} onChange={(e) => setMeetingPoint(e.target.value)} />
            </Field>
            <Field label={t('callup.meetingTime')}>
              <input type="datetime-local" value={meetingTime} disabled={!editable} onChange={(e) => setMeetingTime(e.target.value)} />
            </Field>
            <ErrorAlert error={actions.publish.error ?? actions.saveDraft.error} />
            {actions.publish.isSuccess && <Notice>{t('callup.publishedOk')}</Notice>}
            {editable && (
              <div className="actions">
                {(!status || status === 'DRAFT') && (
                  <button type="button" className="btn" disabled={actions.saveDraft.isPending}
                    onClick={() => actions.saveDraft.mutate(request())}>{t('callup.saveDraft')}</button>
                )}
                <button type="button" className="btn btn-primary" disabled={!sizeOk || !meetingPoint || !meetingTime || actions.publish.isPending}
                  onClick={() => actions.publish.mutate(request())}>
                  {status === 'PUBLISHED' ? t('callup.republish') : t('callup.publish')}
                </button>
              </div>
            )}
          </div>
        </Card>
      </div>
      {(status === 'PUBLISHED' || status === 'LINED_UP') && (
        <LineUpEditor board={data} mutation={actions.publishLineUp} />
      )}
    </>
  );
}
