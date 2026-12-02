import { useState, type FormEvent } from 'react';
import { useParams } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { client, unwrap } from '../../api/client';
import { Card, EmptyState, ErrorAlert, Field, Loading, PageHeader } from '../../components/ui';
import { formatDateTime } from '../../lib/dates';
import { useIsStaff } from '../teams/api';

const MAX_BODY = 2000;

/** UC-13 Post an announcement (one-way; chat is out of scope). */
export function AnnouncementsPage() {
  const teamId = Number(useParams().teamId);
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const isStaff = useIsStaff(teamId);
  const key = ['announcements', teamId];
  const list = useQuery({
    queryKey: key,
    queryFn: () => unwrap(client.GET('/api/teams/{teamId}/announcements', { params: { path: { teamId } } })),
  });
  const [form, setForm] = useState({ title: '', body: '', pinned: false });
  const refresh = () => queryClient.invalidateQueries({ queryKey: key });
  const post = useMutation({
    mutationFn: () => unwrap(client.POST('/api/teams/{teamId}/announcements', { params: { path: { teamId } }, body: form })),
    onSuccess: () => { setForm({ title: '', body: '', pinned: false }); return refresh(); },
  });
  const pin = useMutation({
    mutationFn: ({ id, pinned }: { id: number; pinned: boolean }) =>
      unwrap(client.PATCH('/api/announcements/{id}', { params: { path: { id } }, body: { pinned } })),
    onSuccess: refresh,
  });
  const remove = useMutation({
    mutationFn: (id: number) => unwrap(client.DELETE('/api/announcements/{id}', { params: { path: { id } } })),
    onSuccess: refresh,
  });

  function submit(e: FormEvent) {
    e.preventDefault();
    post.mutate();
  }

  return (
    <>
      <PageHeader title={t('announcements.title')} />
      {isStaff && (
        <Card title={t('announcements.new')}>
          <form className="form" onSubmit={submit}>
            <Field label={t('announcements.titleField')}>
              <input required maxLength={150} value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
            </Field>
            <Field label={t('announcements.body')} hint={`${form.body.length}/${MAX_BODY}`}>
              <textarea required rows={4} maxLength={MAX_BODY} value={form.body} onChange={(e) => setForm({ ...form, body: e.target.value })} />
            </Field>
            <label className="check">
              <input type="checkbox" checked={form.pinned} onChange={(e) => setForm({ ...form, pinned: e.target.checked })} />
              <span>{t('announcements.pin')}</span>
            </label>
            <ErrorAlert error={post.error ?? pin.error} />
            <button className="btn btn-primary" disabled={post.isPending}>{t('announcements.publish')}</button>
          </form>
        </Card>
      )}
      {list.isLoading && <Loading />}
      {list.data?.length === 0 && <EmptyState text={t('announcements.none')} />}
      {list.data?.map((a) => (
        <Card key={a.id} title={`${a.pinned ? '📌 ' : ''}${a.title}`}
          actions={isStaff && (
            <span className="actions">
              <button type="button" className="btn btn-ghost" onClick={() => pin.mutate({ id: a.id, pinned: !a.pinned })}>
                {a.pinned ? t('announcements.unpin') : t('announcements.pin')}
              </button>
              <button type="button" className="btn btn-ghost" onClick={() => remove.mutate(a.id)}>{t('common.delete')}</button>
            </span>
          )}>
          <p className="pre-line">{a.body}</p>
          <p className="muted small">{a.authorName} · {formatDateTime(a.createdAt)}</p>
        </Card>
      ))}
    </>
  );
}
