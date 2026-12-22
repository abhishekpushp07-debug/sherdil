import type { Lang } from '../core/data/strings.ts';

type Table = Readonly<Record<string, readonly string[]>>;
type Listener = (lang: Lang) => void;

export type I18n = {
  readonly lang: Lang;
  t(key: string): string;
  setLang(lang: Lang): void;
  onChange(listener: Listener): () => void;
};

export function createI18n(table: Table, initial: Lang, logMissing?: (key: string) => void): I18n {
  let current = initial;
  const reported = new Set<string>();
  const listeners = new Set<Listener>();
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
    setLang(lang) {
      if (current === lang) return;
      current = lang;
      for (const listener of [...listeners]) {
        if (listeners.has(listener)) listener(lang);
      }
    },
    onChange(listener) {
      const subscription = (lang: Lang) => listener(lang);
      listeners.add(subscription);
      return () => { listeners.delete(subscription); };
    },
  };
}

export function readLang(value: unknown): Lang {
  return value === 1 || value === 2 ? value : 0;
}
