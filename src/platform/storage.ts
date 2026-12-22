import { BACKUP_KEY as bak, SAVE_KEY as key, checkPlayerName, decodeSave, loadSave, newSave, writeSave, type Save } from '../app/save.ts';

export type Storage = {
  get(key: string): string | null;
  set(key: string, value: string): void;
  remove(key: string): void;
};

type NativeStorage = Pick<globalThis.Storage, 'getItem' | 'setItem' | 'removeItem'>;
type BrowserStorage = Storage & { readonly persistent: boolean };

export function memoryStorage(): Storage {
  const values = new Map<string, string>();
  return {
    get: key => values.get(key) ?? null,
    set(key, value) { values.set(key, value); },
    remove(key) { values.delete(key); },
  };
}

export function browserStorage(store: NativeStorage): BrowserStorage {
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

export function safeStorage(win: { readonly localStorage: NativeStorage }): BrowserStorage {
  try { return browserStorage(win.localStorage); }
  catch { return { ...memoryStorage(), persistent: false }; }
}

type NativeProfileStore = Pick<NativeStorage, 'getItem' | 'setItem'>;
type Store = Pick<Storage, 'get' | 'set'> & { readonly persistent?: boolean };
type Status = 'ok' | 'recovered' | 'reset' | 'future' | 'unavailable';
type Kit = Pick<Save, 'owned' | 'wearing' | 'coins'>;
type DailyWallet = Pick<Save, 'playerId' | 'daily' | 'medals' | 'coins'>;
type Profile = {
  persistDaily(before: DailyWallet, reward: DailyWallet): boolean;
  readonly save: Save;
  readonly status: Status;
  persist(intent?: 'confirmed-reset'): boolean;
  persistKit(kit: Kit): boolean;
  persistName(name: string): boolean;
};
type Update = { kind: 'kit'; kit: Kit } | { kind: 'name'; name: string } | { kind: 'daily'; reward: DailyWallet };

// null is an empty slot. An unreadable slot may contain progress and must be protected.
function read(store: Store | undefined, name: string): string | null | undefined {
  try {
    const value = store?.get(name);
    return store?.persistent === false ? undefined : value;
  } catch { return undefined; }
}

export function openProfile(getStorage: () => Store | NativeProfileStore): Profile {
  let store: Store | undefined;
  try {
    const source = getStorage();
    store = 'getItem' in source
      ? { get: name => source.getItem(name), set: (name, value) => source.setItem(name, value) }
      : source;
  } catch { /* Opening the storage provider can fail. */ }

  let raw = read(store, key), backup = read(store, bak);
  const loaded = loadSave({ get: name => (name === key ? raw : backup) ?? null }, newSave().updatedAt);
  const save = loaded.kind === 'newer' ? newSave() : loaded.save;
  let status: Status = loaded.kind === 'newer' ? 'future'
    : raw === undefined || backup === undefined ? 'unavailable'
    : loaded.kind === 'backup' ? 'recovered' : loaded.kind === 'reset' ? 'reset' : 'ok';
  let stars = { ...save.stars }, medals = { ...save.medals };

  // A tab with a stale snapshot cannot safely rotate either slot.
  function matches(expected: string | null | undefined, copy: string | null | undefined): boolean {
    const a = read(store, key), b = read(store, bak);
    if (a === expected && b === copy) return true;
    status = decodeSave(a ?? null).kind === 'future' || decodeSave(b ?? null).kind === 'future'
      ? 'future' : 'unavailable';
    return false;
  }

  function persist(intent?: 'confirmed-reset', update?: Update): boolean {
    if (!store || status === 'future' || raw === undefined || backup === undefined || !matches(raw, backup)) return false;
    const next = { ...save, stars: { ...save.stars }, medals: { ...save.medals } };
    // Publish a staged field only after verifying both slots.
    if (update?.kind === 'kit') {
      next.owned = update.kit.owned;
      next.wearing = update.kit.wearing;
      next.coins = update.kit.coins;
    }
    if (update?.kind === 'daily') {
      next.daily = { ...update.reward.daily };
      next.coins = update.reward.coins;
      Object.assign(next.medals, update.reward.medals);
    }
    if (update?.kind === 'name') next.name = update.name;
    if (intent !== 'confirmed-reset') {
      Object.assign(next.medals, medals);
      for (const [id, earned] of Object.entries(stars)) {
        next.stars[Number(id)] = Math.max(next.stars[Number(id)] ?? 0, earned);
      }
    }
    const source = store;
    let pendingBackup = backup;
    const result = writeSave({
      get(name) {
        const value = read(source, name);
        if (value === undefined) throw new Error('Storage unavailable');
        return value;
      },
      set(name, value) {
        source.set(name, value);
        if (name === bak) pendingBackup = value;
      },
    }, next, new Date().toISOString());
    if (result.kind === 'failed') {
      // A failed main write can leave our own verified backup in place.
      if (matches(raw, pendingBackup)) {
        backup = pendingBackup;
        status = 'unavailable';
      }
      return false;
    }
    const written = JSON.stringify(next);
    if (!matches(written, pendingBackup)) return false;
    raw = written;
    backup = pendingBackup;
    stars = { ...next.stars };
    medals = { ...next.medals };
    Object.assign(save, next);
    status = 'ok';
    return true;
  }

  // A response can cross a kit change, a reset, or a second claim.
  // Commit just the wallet if it still matches the request's original snapshot.
  function persistDaily(before: DailyWallet, reward: DailyWallet): boolean {
    if (save.playerId !== before.playerId || save.playerId !== reward.playerId || save.coins !== before.coins ||
        JSON.stringify(save.daily) !== JSON.stringify(before.daily) ||
        JSON.stringify(save.medals) !== JSON.stringify(before.medals)) return false;
    return persist(undefined, { kind: 'daily', reward });
  }

  return {
    persistDaily, save, get status() { return status; }, persist,
    persistKit: kit => persist(undefined, { kind: 'kit', kit }),
    persistName(name) {
      const checked = checkPlayerName(name);
      return checked.kind === 'ok' && persist(undefined, { kind: 'name', name: checked.name });
    },
  };
}
