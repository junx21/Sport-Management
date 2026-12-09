import { useTranslation } from 'react-i18next';
import { ApiError } from '../api/client';

/** Translates an ApiError code; falls back to the server message (NFR-U3). */
export function useErrorMessage() {
  const { t } = useTranslation();
  return (error: unknown): string => {
    if (!error) return '';
    if (error instanceof ApiError) {
      const key = `errors.${error.code}`;
      return t(key, { defaultValue: error.message || t('errors.GENERIC') });
    }
    return t('errors.GENERIC');
  };
}
