import { decodeSave, newSave, type Save } from '../app/save.ts';

const key = 'sher-choti-save-v1', bak = key + '-bak';
type Store = Pick<Storage, 'getItem' | 'setItem'>;
type Status = 'ok' | 'recovered' | 'reset' | 'future' | 'unavailable';
type Profile = { save: Save; readonly status: Status };

// null is an empty slot. An unreadable slot may contain progress and must be protected.
function read(store: Store | undefined, name: string): string | null | undefined {
  try { return store?.getItem(name); } catch { return undefined; }
}

export function openProfile(getStorage: () => Store): Profile {
  let store: Store | undefined;
  try { store = getStorage(); } catch { /* Accessing window.localStorage can itself throw. */ }

  const raw = read(store, key), backup = read(store, bak);
  const main = decodeSave(raw ?? null), spare = decodeSave(backup ?? null);
  const save = main.kind === 'ok' ? main.save
    : main.kind !== 'future' && spare.kind === 'ok' ? spare.save : newSave();

  let status: Status = 'ok';
  if (main.kind === 'future' || spare.kind === 'future') status = 'future';
  else if (raw === undefined || backup === undefined) status = 'unavailable';
  else if (main.kind !== 'ok' && spare.kind === 'ok') status = 'recovered';
  else if (main.kind !== 'ok' && (main.kind === 'invalid' || spare.kind === 'invalid')) status = 'reset';

  return { save, status };
}
