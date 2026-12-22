import { decodeSave, newSave, type Save } from '../app/save.ts';

export type Storage = {
  get(key: string): string | null;
  set(key: string, value: string): void;
  remove(key: string): void;
};

export function memoryStorage(): Storage {
  const values = new Map<string, string>();
  return {
    get: key => values.get(key) ?? null,
    set(key, value) { values.set(key, value); },
    remove(key) { values.delete(key); },
  };
}

export function browserStorage(
  store: Pick<globalThis.Storage, 'getItem' | 'setItem' | 'removeItem'>,
): Storage & { readonly persistent: boolean } {
  const memory = memoryStorage();
  let persistent = true;
  return {
    get persistent() { return persistent; },
    get(key) {
      if (persistent) {
        try {
          const value = store.getItem(key);
          if (value === null) memory.remove(key);
          else memory.set(key, value);
          return value;
        } catch { persistent = false; }
      }
      return memory.get(key);
    },
    set(key, value) {
      memory.set(key, value);
      if (persistent) {
        try { store.setItem(key, value); } catch { persistent = false; }
      }
    },
    remove(key) {
      memory.remove(key);
      if (persistent) {
        try { store.removeItem(key); } catch { persistent = false; }
      }
    },
  };
}

const key = 'sher-choti-save-v1', bak = key + '-bak';
type Store = Pick<globalThis.Storage, 'getItem' | 'setItem'>;
type Status = 'ok' | 'recovered' | 'reset' | 'future' | 'unavailable';
type Profile = { readonly save: Save; readonly status: Status; persist(): boolean };

// null is an empty slot. An unreadable slot may contain progress and must be protected.
function read(store: Store | undefined, name: string): string | null | undefined {
  try { return store?.getItem(name); } catch { return undefined; }
}

export function openProfile(getStorage: () => Store): Profile {
  let store: Store | undefined;
  try { store = getStorage(); } catch { /* Accessing window.localStorage can itself throw. */ }

  let raw = read(store, key), backup = read(store, bak);
  const main = decodeSave(raw ?? null), spare = decodeSave(backup ?? null);
  const save = main.kind === 'ok' ? main.save
    : main.kind !== 'future' && spare.kind === 'ok' ? spare.save : newSave();

  let status: Status = 'ok';
  if (main.kind === 'future' || spare.kind === 'future') status = 'future';
  else if (raw === undefined || backup === undefined) status = 'unavailable';
  else if (main.kind !== 'ok' && spare.kind === 'ok') status = 'recovered';
  else if (main.kind !== 'ok' && (main.kind === 'invalid' || spare.kind === 'invalid')) status = 'reset';

  let validPrimary = main.kind === 'ok';

  // A tab with a stale snapshot cannot safely rotate either slot.
  function matches(expected: string | null | undefined, copy: string | null | undefined): boolean {
    const a = read(store, key), b = read(store, bak);
    if (a === expected && b === copy) return true;
    status = decodeSave(a ?? null).kind === 'future' || decodeSave(b ?? null).kind === 'future'
      ? 'future' : 'unavailable';
    return false;
  }

  function persist(): boolean {
    if (!store || status === 'future' || status === 'unavailable') return false;
    try {
      const next = { ...save, stars: { ...save.stars }, updatedAt: new Date().toISOString() };
      const previous = decodeSave((validPrimary ? raw : backup) ?? null);
      if (previous.kind === 'ok') {
        for (const [id, stars] of Object.entries(previous.save.stars)) {
          next.stars[Number(id)] = Math.max(next.stars[Number(id)] ?? 0, stars);
        }
        next.medals = { ...save.medals, ...previous.save.medals };
      }
      const text = JSON.stringify(next);
      if (decodeSave(text).kind !== 'ok' || !matches(raw, backup)) return false;

      if (validPrimary && raw != null) {
        store.setItem(bak, raw);
        if (!matches(raw, raw)) return false;
        backup = raw;
      }
      store.setItem(key, text);
      if (!matches(text, backup)) return false;
      raw = text;
      validPrimary = true;
      status = 'ok';
      Object.assign(save, next);
      return true;
    } catch {
      status = 'unavailable';
      return false;
    }
  }

  return { save, get status() { return status; }, persist };
}
