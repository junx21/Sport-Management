import { useState } from 'react';
import { useNavigate, useParams } from 'react-router';
import { useTranslation } from 'react-i18next';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { client, unwrap, type Schemas } from '../../api/client';
import { Card, ErrorAlert, Notice, PageHeader } from '../../components/ui';

const MAX_BYTES = 1024 * 1024;
const CSV_EXAMPLE = 'date,time,opponent,venue,home_away\n2026-09-12,10:30,CF Rival,Campo Municipal,HOME';

function formData(file: File) {
  const data = new FormData();
  data.append('file', file);
  return data;
}

/** UC-06 Import fixtures from CSV: preview, then confirm (atomic import). */
export function ImportFixturesPage() {
  const { teamId = '0' } = useParams();
  const { t } = useTranslation();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [file, setFile] = useState<File | null>(null);
  const [preview, setPreview] = useState<Schemas['ImportPreview'] | null>(null);
  const [tooLarge, setTooLarge] = useState(false);
  const path = { teamId: Number(teamId) };

  const check = useMutation({
    mutationFn: (f: File) => unwrap(client.POST('/api/teams/{teamId}/fixtures/preview', {
      params: { path }, body: { file: '' }, bodySerializer: () => formData(f),
    })),
    onSuccess: setPreview,
  });
  const run = useMutation({
    mutationFn: (onlyValid: boolean) => unwrap(client.POST('/api/teams/{teamId}/fixtures/import', {
      params: { path, query: { onlyValid } }, body: { file: '' }, bodySerializer: () => formData(file!),
    })),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['events'] });
      navigate('/calendar');
    },
  });

  function choose(f: File | undefined) {
    setPreview(null);
    setTooLarge(false);
    if (!f) return;
    if (f.size > MAX_BYTES) {
      setFile(null);
      setTooLarge(true);
      return;
    }
    setFile(f);
    check.mutate(f);
  }

  return (
    <>
      <PageHeader title={t('import.title')} />
      <Card>
        <p className="muted">{t('import.help')}</p>
        <pre className="code">{CSV_EXAMPLE}</pre>
        <input type="file" accept=".csv,text/csv" aria-label={t('import.file')} onChange={(e) => choose(e.target.files?.[0])} />
        {tooLarge && <p className="alert alert-error" role="alert">{t('errors.FILE_TOO_LARGE')}</p>}
        <ErrorAlert error={check.error ?? run.error} />
        {preview && (
          <>
            <Notice>{t('import.summary', { valid: preview.validRows, invalid: preview.invalidRows })}</Notice>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>{t('import.line')}</th><th>{t('import.date')}</th><th>{t('event.opponent')}</th>
                    <th>{t('event.venue')}</th><th>{t('import.errors')}</th>
                  </tr>
                </thead>
                <tbody>
                  {preview.rows.map((r) => (
                    <tr key={r.line} className={r.errors.length ? 'row-error' : ''}>
                      <td>{r.line}</td><td>{r.date} {r.time}</td><td>{r.opponent}</td><td>{r.venue}</td>
                      <td>{r.errors.join('; ') || '✓'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="actions">
              <button type="button" className="btn btn-primary" disabled={run.isPending || preview.invalidRows > 0}
                onClick={() => run.mutate(false)}>{t('import.importAll')}</button>
              {preview.invalidRows > 0 && preview.validRows > 0 && (
                <button type="button" className="btn" disabled={run.isPending} onClick={() => run.mutate(true)}>
                  {t('import.importValid', { count: preview.validRows })}
                </button>
              )}
            </div>
          </>
        )}
      </Card>
    </>
  );
}
