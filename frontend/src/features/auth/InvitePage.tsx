import { useState, type FormEvent } from 'react';
import { Link, useNavigate, useParams } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { client, unwrap, type Schemas } from '../../api/client';
import { useAuth } from '../../auth/AuthContext';
import { ErrorAlert, Field, Loading } from '../../components/ui';
import { AuthLayout } from './LoginPage';

/** UC-03 accept an invitation; UC-04 a parent registers or selects the child (with consent, NFR-L1). */
export function InvitePage() {
  const { token = '' } = useParams();
  const { t } = useTranslation();
  const { user, reloadRoles } = useAuth();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const preview = useQuery({
    queryKey: ['invitation', token],
    queryFn: () => unwrap(client.GET('/api/public/invitations/{token}', { params: { path: { token } } })),
  });
  const [form, setForm] = useState<Schemas['AcceptInvitationRequest']>({ guardianConsent: false });
  const accept = useMutation({
    mutationFn: () =>
      unwrap(client.POST('/api/invitations/{token}/accept', { params: { path: { token } }, body: form })),
    onSuccess: async (res) => {
      await reloadRoles();
      await queryClient.invalidateQueries();
      navigate(`/teams/${res.teamId}/members`);
    },
  });

  if (preview.isLoading) return <AuthLayout><Loading /></AuthLayout>;
  if (preview.error || !preview.data) return <AuthLayout><ErrorAlert error={preview.error} /></AuthLayout>;
  const inv = preview.data;
  const here = `/invite/${token}`;

  function submit(e: FormEvent) {
    e.preventDefault();
    accept.mutate();
  }

  return (
    <AuthLayout>
      <h1>{t('invite.title', { team: inv.teamName })}</h1>
      <p>{t('invite.summary', { club: inv.clubName, role: t(`invite.roles.${inv.role}`) })}</p>
      {!inv.usable && <p className="alert alert-error">{t('invite.notUsable')}</p>}
      {inv.usable && !user && (
        <p className="actions">
          <Link className="btn btn-primary" to="/register" state={{ from: here }}>{t('auth.register')}</Link>
          <Link className="btn" to="/login" state={{ from: here }}>{t('auth.login')}</Link>
        </p>
      )}
      {inv.usable && user && (
        <form className="form" onSubmit={submit}>
          {inv.role !== 'COACH' && (
            <>
              <p className="muted">{inv.role === 'PARENT' ? t('invite.childData') : t('invite.playerData')}</p>
              <Field label={t('common.firstName')}>
                <input required maxLength={100} value={form.firstName ?? ''}
                  onChange={(e) => setForm({ ...form, firstName: e.target.value })} />
              </Field>
              <Field label={t('common.lastName')}>
                <input required maxLength={100} value={form.lastName ?? ''}
                  onChange={(e) => setForm({ ...form, lastName: e.target.value })} />
              </Field>
              <Field label={t('common.birthDate')}>
                <input type="date" required value={form.birthDate ?? ''}
                  onChange={(e) => setForm({ ...form, birthDate: e.target.value })} />
              </Field>
            </>
          )}
          {inv.role === 'PARENT' && (
            <label className="check">
              <input type="checkbox" required checked={form.guardianConsent ?? false}
                onChange={(e) => setForm({ ...form, guardianConsent: e.target.checked })} />
              <span>{t('invite.consent')}</span>
            </label>
          )}
          <ErrorAlert error={accept.error} />
          <button className="btn btn-primary btn-block" disabled={accept.isPending}>{t('invite.accept')}</button>
        </form>
      )}
    </AuthLayout>
  );
}
