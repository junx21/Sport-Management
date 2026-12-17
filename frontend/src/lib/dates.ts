import i18n from '../i18n';

/** The club is in Europe/Madrid: dates are always shown in that time zone (Table 4.5). */
export const CLUB_TIME_ZONE = 'Europe/Madrid';

function locale() {
  return i18n.language === 'en' ? 'en-GB' : 'es-ES';
}

export function formatDateTime(iso: string | undefined): string {
  if (!iso) return '';
  return new Intl.DateTimeFormat(locale(), {
    weekday: 'short', day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit', timeZone: CLUB_TIME_ZONE,
  }).format(new Date(iso));
}

export function formatTime(iso: string): string {
  return new Intl.DateTimeFormat(locale(), { hour: '2-digit', minute: '2-digit', timeZone: CLUB_TIME_ZONE })
    .format(new Date(iso));
}

export function formatDate(iso: string): string {
  return new Intl.DateTimeFormat(locale(), { day: 'numeric', month: 'long', year: 'numeric', timeZone: CLUB_TIME_ZONE })
    .format(new Date(iso));
}

/** A calendar date (YYYY-MM-DD) as "12 dic 2026". */
export function formatShortDate(day: string): string {
  return new Intl.DateTimeFormat(locale(), { day: 'numeric', month: 'short', year: 'numeric', timeZone: 'UTC' })
    .format(new Date(`${day}T00:00:00Z`));
}

/** Parts of a date for the calendar cards: "SAT", "12", "DEC". */
export function formatDayParts(iso: string): { weekday: string; day: string; month: string } {
  const date = new Date(iso);
  const part = (options: Intl.DateTimeFormatOptions) =>
    new Intl.DateTimeFormat(locale(), { ...options, timeZone: CLUB_TIME_ZONE }).format(date).replace('.', '');
  return { weekday: part({ weekday: 'short' }), day: part({ day: 'numeric' }), month: part({ month: 'short' }) };
}

export function formatMonth(date: Date): string {
  const text = new Intl.DateTimeFormat(locale(), { month: 'long', year: 'numeric' }).format(date);
  return text.charAt(0).toUpperCase() + text.slice(1);
}

/** Short names of the weekdays, Monday first. */
export function weekdayNames(): string[] {
  const monday = new Date(2024, 0, 1); // a Monday
  return Array.from({ length: 7 }, (_, i) => new Intl.DateTimeFormat(locale(), { weekday: 'short' })
    .format(new Date(monday.getFullYear(), 0, 1 + i)));
}

/** Key YYYY-MM-DD of the day of an instant in the club time zone. */
export function dayKey(iso: string | Date): string {
  const parts = new Intl.DateTimeFormat('en-CA', { year: 'numeric', month: '2-digit', day: '2-digit', timeZone: CLUB_TIME_ZONE })
    .format(typeof iso === 'string' ? new Date(iso) : iso);
  return parts;
}

/** Value of an <input type="datetime-local"> (browser time) to an ISO instant. */
export function localInputToIso(value: string): string {
  return new Date(value).toISOString();
}

/** ISO instant to the value of an <input type="datetime-local"> in browser time. */
export function isoToLocalInput(iso: string | undefined): string {
  if (!iso) return '';
  const d = new Date(iso);
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

/** Monday-first grid of the weeks that contain the given month. */
export function monthGrid(month: Date): Date[] {
  const first = new Date(month.getFullYear(), month.getMonth(), 1);
  const offset = (first.getDay() + 6) % 7;
  const start = new Date(first);
  start.setDate(first.getDate() - offset);
  return Array.from({ length: 42 }, (_, i) => {
    const d = new Date(start);
    d.setDate(start.getDate() + i);
    return d;
  });
}
