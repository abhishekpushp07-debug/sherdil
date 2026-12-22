import type { Lang } from '../core/data/strings.ts';

type Table = Readonly<Record<string, readonly string[]>>;

export type I18n = {
  readonly lang: Lang;
  t(key: string): string;
  setLang(lang: Lang): void;
};

export function createI18n(table: Table, initial: Lang, logMissing?: (key: string) => void): I18n {
  let current = initial;
  const reported = new Set<string>();
  return {
    get lang() { return current; },
    t(key) {
      const row = Object.hasOwn(table, key) ? table[key] : undefined;
      const text = row?.[current] || row?.[2];
      if (text) return text;
      if (logMissing && !reported.has(key)) {
        reported.add(key);
        logMissing(key);
      }
      return key;
    },
    setLang(lang) { current = lang; },
  };
}
