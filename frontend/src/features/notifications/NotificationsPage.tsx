import { useNavigate } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { client, unwrap, type Schemas } from '../../api/client';
import { EmptyState, ErrorAlert, Loading, PageHeader } from '../../components/ui';
import { formatDateTime } from '../../lib/dates';
import { linkPath } from './linkPath';

/** In-app inbox (UC-13, UC-14). One tap opens the event (NFR-U1). */
export function NotificationsPage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const list = useQuery({ queryKey: ['notifications'], queryFn: () => unwrap(client.GET('/api/notifications')) });
  const refresh = () => queryClient.invalidateQueries({ queryKey: ['notifications'] });
  const read = useMutation({
    mutationFn: (id: number) => unwrap(client.POST('/api/notifications/{id}/read', { params: { path: { id } } })),
    onSuccess: refresh,
  });
  const readAll = useMutation({ mutationFn: () => unwrap(client.POST('/api/notifications/read-all')), onSuccess: refresh });

  function open(n: Schemas['NotificationView']) {
    if (!n.read) read.mutate(n.id);
    const path = linkPath(n.link);
    if (path) navigate(path);
  }

  return (
    <>
      <PageHeader title={t('notifications.title')}
        actions={<button type="button" className="btn" onClick={() => readAll.mutate()}>{t('notifications.readAll')}</button>} />
      {list.isLoading && <Loading />}
      <ErrorAlert error={list.error} />
      {list.data?.length === 0 && <EmptyState text={t('notifications.none')} />}
      <ul className="notification-list">
        {list.data?.map((n) => (
          <li key={n.id}>
            <button type="button" className={`notification${n.read ? '' : ' unread'}`} onClick={() => open(n)}>
              <strong>{n.title}</strong>
              <span>{n.body}</span>
              <span className="muted small">{formatDateTime(n.createdAt)}</span>
            </button>
          </li>
        ))}
      </ul>
    </>
  );
}
