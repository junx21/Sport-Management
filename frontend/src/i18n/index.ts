import i18n from 'i18next';
import { initReactI18next } from 'react-i18next';
import es from './locales/es.json';
import en from './locales/en.json';
import { tokenStore } from '../auth/tokenStore';

/** NFR-U3: the UI is available in Spanish and English. */
export const LANGUAGES = ['es', 'en'] as const;

void i18n.use(initReactI18next).init({
  resources: { es: { translation: es }, en: { translation: en } },
  lng: LANGUAGES.includes(tokenStore.locale() as 'es') ? tokenStore.locale() : 'es',
  fallbackLng: 'es',
  interpolation: { escapeValue: false },
  returnNull: false,
});

i18n.on('languageChanged', (lng) => {
  tokenStore.setLocale(lng);
  document.documentElement.lang = lng;
});

export default i18n;
