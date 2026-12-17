import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join } from 'node:path';
import { describe, expect, it } from 'vitest';
import es from './locales/es.json';
import en from './locales/en.json';

/** NFR-U3: every key used in the code exists in both languages, and both files have the same keys. */
function keys(obj: object, prefix = ''): string[] {
  return Object.entries(obj).flatMap(([k, v]) =>
    typeof v === 'object' && v !== null ? keys(v, `${prefix}${k}.`) : [`${prefix}${k}`]);
}

function sources(dir: string): string[] {
  return readdirSync(dir).flatMap((name) => {
    const path = join(dir, name);
    if (statSync(path).isDirectory()) return sources(path);
    return /\.tsx?$/.test(name) && !name.includes('.test.') ? [path] : [];
  });
}

const esKeys = new Set(keys(es));
const enKeys = new Set(keys(en));
const plural = (set: Set<string>, key: string) => set.has(key) || set.has(`${key}_one`);

describe('translations', () => {
  it('Spanish and English have the same keys', () => {
    expect([...esKeys].filter((k) => !enKeys.has(k))).toEqual([]);
    expect([...enKeys].filter((k) => !esKeys.has(k))).toEqual([]);
  });

  it('every static key used in the code exists', () => {
    const used = new Set<string>();
    for (const file of sources(join(import.meta.dirname, '..'))) {
      for (const m of readFileSync(file, 'utf8').matchAll(/\bt\(\s*'([a-zA-Z0-9_.]+)'/g)) used.add(m[1]);
    }
    const missing = [...used].filter((k) => !plural(esKeys, k) || !plural(enKeys, k));
    expect(missing).toEqual([]);
    expect(used.size).toBeGreaterThan(100);
  });

  it('dynamic keys cover every enum value of the API', () => {
    const enums: Record<string, string[]> = {
      'availability.status': ['AVAILABLE', 'DOUBTFUL', 'NOT_AVAILABLE', 'NO_RESPONSE'],
      'availability.reasons': ['MEDICAL', 'WORK', 'STUDIES', 'PERSONAL', 'HOLIDAY'],
      'absences.categories': ['INJURY', 'ILLNESS', 'HOLIDAY', 'SCHOOL_TRIP', 'OTHER'],
      'callup.statuses': ['NEW', 'DRAFT', 'PUBLISHED', 'LINED_UP', 'CANCELLED'],
      'callup.roles': ['STARTER', 'SUB'],
      positions: ['GK', 'DF', 'MF', 'FW'],
      'invite.roles': ['PLAYER', 'PARENT', 'COACH'],
      'calendar.types': ['MATCH', 'TRAINING'],
      'parentLinks.statuses': ['PENDING', 'APPROVED', 'REJECTED'],
    };
    for (const [prefix, values] of Object.entries(enums)) {
      for (const v of values) expect(esKeys.has(`${prefix}.${v}`) && enKeys.has(`${prefix}.${v}`), `${prefix}.${v}`).toBe(true);
    }
  });
});
