import banned from '../../design/bad_words.json' with { type: 'json' };
import { DEFAULT_COMFORT, type Comfort } from '../render/comfort.ts';
import { ENDLESS, MISSIONS } from '../core/data/missions.ts';
import type { EnemyKind, RunResult, Stats } from '../core/types.ts';
import { ENEMY_KINDS } from '../core/data/enemies.ts';
import shop from '../../design/shop.json' with { type: 'json' };
import type { Lang } from '../core/data/strings.ts';
import type { Storage } from '../platform/storage.ts';

export const SAVE_KEY = 'sher-choti-save-v1';
export const BACKUP_KEY = `${SAVE_KEY}-bak`;

export type Save = {
  v: 2;
  comfort: Comfort;
  playerId: string | null; // server id once signed in
  name: string;
  lang: Lang; // Hinglish, Hindi, English
  blood: boolean; sound: boolean; music: boolean; vibrate: boolean; shake: boolean;
  birthYear: number | null; adsPersonal: boolean;
  stars: Record<number, number>; // mission id -> best 0..3
  marks: Record<number, { quick: boolean; healthy: boolean }>;
  best: Record<number, { seconds: number; kills: number }>;
  endlessBest: number; // seconds
  coins: number;
  totals: { runs: number; wins: number; kills: number; seconds: number; byKind: Record<EnemyKind, number> };
  owned: { uniforms: string[]; guns: string[]; helmets: string[] };
  wearing: { uniform: string; gun: string; helmet: string };
  medals: Record<string, string>; // medal id -> ISO date earned
  daily: { lastDay: string | null; streakDay: number; claims: number; unsentDay: string | null };
  seen: string[]; // tutorial lines and enemy introductions already shown
  cloudVersion: number; // last version the server confirmed
  updatedAt: string; // ISO time of the last write
};

const defaultName = 'Fauji';

export function checkName(text: string): { kind: 'ok'; name: string } | { kind: 'length' } {
  const name = text.trim().replace(/\s+/gu, ' ');
  const length = Array.from(name).length;
  return length >= 3 && length <= 16 ? { kind: 'ok', name } : { kind: 'length' };
}

export function checkPlayerName(text: string) {
  const result = checkName(text);
  if (result.kind !== 'ok') return result;
  if (/[\p{Cc}\p{Cs}\p{Bidi_Control}]/u.test(result.name)) return { kind: 'notAllowed' } as const;
  const key = result.name.normalize('NFKC').toLowerCase().replace(/[^\p{L}\p{M}\p{N}]/gu, '');
  return banned.some(word => key.includes(word)) ? { kind: 'notAllowed' } as const : result;
}

function readName(value: unknown): string {
  if (typeof value !== 'string') return defaultName;
  const checked = checkPlayerName(value);
  return checked.kind === 'ok' ? checked.name : defaultName;
}

const freeEquipment: Save['wearing'] = {
  uniform: shop.uniforms[0]?.id ?? 'default',
  gun: shop.guns[0]?.id ?? 'default',
  helmet: shop.helmets[0]?.id ?? 'default',
};

// Callers without a recorded write keep the prototype's epoch timestamp.
export function newSave(nowIso = '1970-01-01T00:00:00.000Z'): Save {
  return {
    v: 2, comfort: { ...DEFAULT_COMFORT },
    playerId: null, name: defaultName, lang: 0, blood: true, sound: true, music: true, vibrate: true, shake: true,
    birthYear: null, adsPersonal: false, stars: {}, marks: {}, best: {}, endlessBest: 0, coins: 0,
    totals: {
      runs: 0, wins: 0, kills: 0, seconds: 0,
      byKind: { sipahi: 0, tez: 0, bhaari: 0, bunker: 0, sniper: 0, top: 0, drone: 0, boss: 0 },
    },
    owned: { uniforms: [freeEquipment.uniform], guns: [freeEquipment.gun], helmets: [freeEquipment.helmet] },
    wearing: { ...freeEquipment },
    medals: {}, daily: { lastDay: null, streakDay: 0, claims: 0, unsentDay: null }, seen: [],
    cloudVersion: 0, updatedAt: nowIso,
  };
}

function record(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function count(value: unknown): value is number {
  return typeof value === 'number' && Number.isSafeInteger(value) && value >= 0;
}

function missionId(key: string): boolean {
  const id = Number(key);
  return Number.isSafeInteger(id) && id > 0 && String(id) === key;
}

// Optional on disk since earlier v1 profiles kept only the best star count.
function readMarks(value: unknown): Save['marks'] {
  const marks: Save['marks'] = {};
  if (record(value)) for (const [key, entry] of Object.entries(value)) {
    if (!missionId(key) || !record(entry)) continue;
    const { quick, healthy } = entry;
    if (typeof quick === 'boolean' && typeof healthy === 'boolean') marks[Number(key)] = { quick, healthy };
  }
  return marks;
}

export function recordStars(save: Save, mission: number, stars: number): Save {
  if (!count(mission) || mission === 0 || !count(stars) || stars > 3 || stars <= (save.stars[mission] ?? -1)) {
    return { ...save };
  }
  return { ...save, stars: { ...save.stars, [mission]: stars } };
}

export function recordMarks(
  save: Save, mission: number, marks: Readonly<{ win: boolean; quick: boolean; healthy: boolean }>,
): Save {
  if (!marks.win || !count(mission) || mission === 0) return save;
  const previous = save.marks[mission];
  if ((!marks.quick || previous?.quick) && (!marks.healthy || previous?.healthy)) return save;
  const quick = previous?.quick || marks.quick;
  const healthy = previous?.healthy || marks.healthy;
  return { ...save, marks: { ...save.marks, [mission]: { quick, healthy } } };
}

/** A time of zero is untimed unless the caller identifies it as a win. */
export function recordBest(save: Save, mission: number, time: number, kills: number, won = time > 0): Save {
  if (!count(mission) || mission === 0 || !seconds(time) || !count(kills)) return { ...save };
  const previous = save.best[mission];
  let bestSeconds = previous?.seconds ?? 0;
  if (won && (bestSeconds === 0 || time < bestSeconds)) bestSeconds = time;
  const bestKills = Math.max(previous?.kills ?? 0, kills);
  if (previous?.seconds === bestSeconds && previous.kills === bestKills) return { ...save };
  return { ...save, best: { ...save.best, [mission]: { seconds: bestSeconds, kills: bestKills } } };
}

export function addCoins(save: Save, amount: number): Save {
  if (!count(amount) || amount === 0) return save;
  const coins = save.coins + amount;
  return count(coins) ? { ...save, coins } : save;
}

export function spendCoins(save: Save, amount: number): { kind: 'ok'; save: Save } | { kind: 'short' } {
  if (!count(amount) || !count(save.coins) || amount > save.coins) return { kind: 'short' };
  return { kind: 'ok', save: { ...save, coins: save.coins - amount } };
}

export function awardMedal(save: Save, id: string, isoDate: string): Save {
  if (!nonempty(id) || Object.hasOwn(save.medals, id) || (!day(isoDate) && !timestamp(isoDate))) return save;
  return { ...save, medals: { ...save.medals, [id]: isoDate } };
}

export function applyTotals(
  save: Save, result: Readonly<Pick<RunResult, 'won' | 'kills' | 'seconds'>>, byKind: Readonly<Stats['byKind']>,
): Save {
  if (typeof result.won !== 'boolean' || !count(result.kills) || !seconds(result.seconds) || !record(byKind)) return save;
  const previous = save.totals;
  const counts = { ...previous.byKind };
  for (const kind of ENEMY_KINDS) {
    if (!count(byKind[kind])) return save;
    counts[kind] += byKind[kind];
  }
  const totals = {
    runs: previous.runs + 1,
    wins: previous.wins + (result.won ? 1 : 0),
    kills: previous.kills + result.kills,
    seconds: previous.seconds + result.seconds,
    byKind: counts,
  };
  return validTotals(totals) ? { ...save, totals } : save;
}

/** Settle one finished run. The caller invokes this once when the world ends. */
export function finishMission(
  save: Save, result: Readonly<Pick<RunResult, 'won' | 'stars' | 'seconds' | 'kills'> & { missionId: number }>,
  byKind: Readonly<Stats['byKind']>,
): Save {
  const { missionId, won, stars, seconds, kills } = result;
  const endless = missionId === ENDLESS.id;
  if (!endless && !MISSIONS.some(mission => mission.id === missionId)) return save;
  const settled = applyTotals(save, result, byKind);
  if (settled === save) return save;
  if (endless) return { ...settled, endlessBest: Math.max(save.endlessBest, seconds) };
  const best = recordBest(settled, missionId, seconds, kills, won);
  return won ? recordStars(best, missionId, stars) : best;
}

function validStars(value: unknown): value is Save['stars'] {
  return record(value) && Object.entries(value).every(([id, stars]) =>
    missionId(id) && count(stars) && stars <= 3);
}

export function createSaver(
  write: (save: Save) => void | { kind: 'ok' | 'failed' },
  schedule: (callback: () => void, ms: number) => (() => void) | void,
) {
  let pending: Save | undefined;
  let cancel: (() => void) | undefined;
  let generation = 0;

  function resetTimer(): number {
    const token = ++generation;
    const stop = cancel;
    cancel = undefined;
    stop?.();
    return token;
  }

  function flush(): void {
    const save = pending;
    if (!save) return;
    pending = undefined;
    const token = resetTimer();
    // A write may queue another update. Keep only the newest pending value.
    if (write(save)?.kind === 'failed' && generation === token) pending = save;
  }

  return {
    change(save: Save): void {
      pending = save;
      const token = resetTimer();
      const stop = schedule(() => {
        if (generation === token) flush();
      }, 500);
      if (generation === token) cancel = stop ?? undefined;
      else stop?.();
    },
    flush,
  };
}

function language(value: unknown): value is Lang {
  return value === 0 || value === 1 || value === 2;
}

function fromPrototype(value: Record<string, unknown>): Save | null {
  if (!Object.keys(value).every(key => ['v', 'stars', 'lang', 'blood'].includes(key))) return null;
  const { stars, lang, blood } = value;
  if (!validStars(stars) || !language(lang) || typeof blood !== 'boolean') return null;
  return { ...newSave(), stars: { ...stars }, lang, blood };
}

type Step = (fields: Record<string, unknown>) => Record<string, unknown> | null;
const steps: Readonly<Partial<Record<number, Step>>> = {
  0: fields => {
    const prototype = fromPrototype(fields);
    if (!prototype) return null;
    const { comfort: _, ...legacy } = prototype;
    return { ...legacy, v: 1 };
  },
  1: fields => ({ ...fields, v: 2, comfort: { ...DEFAULT_COMFORT } }),
};

function readComfort(raw: unknown): Comfort {
  const result = { ...DEFAULT_COMFORT };
  if (!record(raw)) return result;
  for (const key of ['lessShake', 'bigText', 'leftPause'] as const) {
    const value = raw[key];
    if (typeof value === 'boolean') result[key] = value;
  }
  if (raw.numbers === 'hindi' || raw.numbers === 'latin') result.numbers = raw.numbers;
  if (raw.holdSkip === 'short' || raw.holdSkip === 'normal' || raw.holdSkip === 'long') result.holdSkip = raw.holdSkip;
  return result;
}

function readUnsentDay(value: unknown): string | null {
  return typeof value === 'string' && day(value) ? value : null;
}

// Repair optional additions before comparing a complete profile with its backup.
function readCurrent(fields: Record<string, unknown>): Save | null {
  const rawDaily = fields.daily;
  const daily = record(rawDaily) ? { ...rawDaily, unsentDay: readUnsentDay(rawDaily.unsentDay) } : rawDaily;
  const current = {
    ...fields, daily, name: readName(fields.name), comfort: readComfort(fields.comfort), marks: readMarks(fields.marks), shake: fields.shake !== false,
  };
  return validCurrent(current) ? current : null;
}

export function migrate(value: unknown): Save | null {
  if (!record(value)) return null;
  if (!('v' in value)) {
    // A complete profile can lack its marker. Keep its equipment, medals and timestamps.
    const current = readCurrent({ ...value, v: 2 });
    if (current) return current;
  }
  const start = 'v' in value ? value.v : 0;
  if (!count(start) || start > 2) return null;
  let fields = value;
  for (let version = start; version < 2; version++) {
    const next = steps[version]?.(fields);
    if (!next || next.v !== version + 1) return null;
    fields = next;
  }
  return readCurrent(fields);
}

function seconds(value: unknown): boolean {
  return typeof value === 'number' && value >= 0 && value <= Number.MAX_SAFE_INTEGER;
}

function nonempty(value: unknown): value is string {
  return typeof value === 'string' && value.trim().length > 0;
}

function strings(value: unknown): value is string[] {
  return Array.isArray(value) && value.every(nonempty);
}

function day(value: unknown): boolean {
  if (typeof value !== 'string' || !/^\d{4}-\d{2}-\d{2}$/.test(value)) return false;
  const date = new Date(value);
  return Number.isFinite(date.getTime()) && date.toISOString().startsWith(value);
}

function timestamp(value: unknown): boolean {
  return typeof value === 'string' && day(value.slice(0, 10))
    && /^.{10}T([01]\d|2[0-3]):[0-5]\d:[0-5]\d(\.\d+)?(Z|[+-]\d\d:\d\d)$/.test(value)
    && Number.isFinite(Date.parse(value));
}

const enemyKinds = Object.keys(newSave().totals.byKind);

function validTotals(value: unknown): boolean {
  if (!record(value)) return false;
  const { runs, wins, kills, seconds: time, byKind } = value;
  return count(runs) && count(wins) && wins <= runs && count(kills) && seconds(time)
    && record(byKind) && Object.keys(byKind).length === enemyKinds.length
    && enemyKinds.every(kind => count(byKind[kind]));
}

function validEquipment(owned: unknown, wearing: unknown): boolean {
  return record(owned) && record(wearing)
    && strings(owned.uniforms) && nonempty(wearing.uniform) && owned.uniforms.includes(wearing.uniform)
    && strings(owned.guns) && nonempty(wearing.gun) && owned.guns.includes(wearing.gun)
    && strings(owned.helmets) && nonempty(wearing.helmet) && owned.helmets.includes(wearing.helmet);
}

function validCurrent(s: Record<string, unknown> & Pick<Save, 'marks' | 'comfort'>): s is Save {
  const { best, medals, daily, birthYear } = s;
  return s.v === 2 && (s.playerId === null || nonempty(s.playerId)) && language(s.lang)
    && [s.blood, s.sound, s.music, s.vibrate, s.shake, s.adsPersonal].every(v => typeof v === 'boolean')
    && (birthYear === null || (count(birthYear) && birthYear >= 1000 && birthYear <= 9999))
    && validStars(s.stars) && record(best) && Object.entries(best).every(([id, run]) =>
      missionId(id) && record(run) && seconds(run.seconds) && count(run.kills))
    && seconds(s.endlessBest) && count(s.coins) && validTotals(s.totals)
    && validEquipment(s.owned, s.wearing)
    && record(medals) && Object.entries(medals).every(([id, date]) => nonempty(id) && (day(date) || timestamp(date)))
    && record(daily) && (daily.lastDay === null || day(daily.lastDay))
    && (daily.unsentDay === null || day(daily.unsentDay))
    && count(daily.streakDay) && count(daily.claims)
    && strings(s.seen) && count(s.cloudVersion) && timestamp(s.updatedAt);
}

type Decoded = { kind: 'empty' } | { kind: 'invalid' } | { kind: 'future' } | { kind: 'ok'; save: Save };

export function decodeSave(raw: string | null): Decoded {
  if (raw === null) return { kind: 'empty' };
  let value: unknown;
  try { value = JSON.parse(raw); } catch { return { kind: 'invalid' }; }
  if (!record(value)) return { kind: 'invalid' };
  if (typeof value.v === 'number' && Number.isInteger(value.v) && value.v > 2) return { kind: 'future' };
  // Raw decoding is strict. Only the loader may repair a missing profile marker.
  const save = 'v' in value ? migrate(value) : fromPrototype(value);
  return save ? { kind: 'ok', save } : { kind: 'invalid' };
}

function finiteNumber(value: unknown): value is number {
  return typeof value === 'number' && Number.isFinite(value);
}

function nonNegative(value: unknown): value is number {
  return finiteNumber(value) && value >= 0;
}

/** Repair parsed data field by field. Storage acceptance is handled by decodeSave. */
export function validate(raw: unknown, nowIso: string): Save {
  const save = newSave(nowIso);
  if (!record(raw)) return save;

  save.name = readName(raw.name);
  if (raw.v !== 1 && raw.v !== 0) save.comfort = readComfort(raw.comfort);
  if (language(raw.lang)) save.lang = raw.lang;
  for (const flag of ['blood', 'sound', 'music', 'vibrate', 'shake', 'adsPersonal'] as const) {
    const value = raw[flag];
    if (typeof value === 'boolean') save[flag] = value;
  }
  if (typeof raw.playerId === 'string') save.playerId = raw.playerId;
  if (count(raw.birthYear) && raw.birthYear >= 1900 && raw.birthYear <= 2100) save.birthYear = raw.birthYear;
  if (nonNegative(raw.endlessBest)) save.endlessBest = raw.endlessBest;
  if (nonNegative(raw.coins)) save.coins = Math.floor(raw.coins);
  if (nonNegative(raw.cloudVersion)) save.cloudVersion = Math.floor(raw.cloudVersion);

  if (record(raw.stars)) for (const [key, stars] of Object.entries(raw.stars)) {
    const id = Number(key);
    if (!missionId(key) || id > 21 || !finiteNumber(stars)) continue;
    save.stars[id] = Math.min(3, Math.max(0, Math.floor(stars)));
  }
  save.marks = readMarks(raw.marks);
  if (record(raw.best)) for (const [key, run] of Object.entries(raw.best)) {
    if (!missionId(key) || !record(run)) continue;
    const { seconds: time, kills } = run;
    if (nonNegative(time) && nonNegative(kills)) save.best[Number(key)] = { seconds: time, kills };
  }
  if (record(raw.totals)) {
    for (const key of ['runs', 'wins', 'kills', 'seconds'] as const) {
      const value = raw.totals[key];
      if (nonNegative(value)) save.totals[key] = value;
    }
    if (record(raw.totals.byKind)) for (const kind of ENEMY_KINDS) {
      const value = raw.totals.byKind[kind];
      if (nonNegative(value)) save.totals.byKind[kind] = value;
    }
  }
  const owned = record(raw.owned) ? raw.owned : undefined;
  const wearing = record(raw.wearing) ? raw.wearing : undefined;
  for (const [list, slot] of [['uniforms', 'uniform'], ['guns', 'gun'], ['helmets', 'helmet']] as const) {
    const ids = owned?.[list];
    if (Array.isArray(ids)) save.owned[list] = [...new Set([freeEquipment[slot], ...ids.filter(nonempty)])];
    const worn = wearing?.[slot];
    if (typeof worn === 'string' && save.owned[list].includes(worn)) save.wearing[slot] = worn;
  }
  if (record(raw.medals)) {
    const entries = Object.entries(raw.medals).filter((entry): entry is [string, string] => typeof entry[1] === 'string');
    save.medals = Object.fromEntries(entries);
  }
  if (Array.isArray(raw.seen)) {
    const lines = raw.seen.filter((line: unknown): line is string => typeof line === 'string');
    save.seen = [...new Set(lines)];
  }
  if (record(raw.daily)) {
    const { lastDay, streakDay, claims, unsentDay } = raw.daily;
    if (typeof lastDay === 'string') save.daily.lastDay = lastDay;
    if (nonNegative(streakDay)) save.daily.streakDay = Math.floor(streakDay);
    if (nonNegative(claims)) save.daily.claims = Math.floor(claims);
    save.daily.unsentDay = readUnsentDay(unsentDay);
  }
  if (typeof raw.updatedAt === 'string') save.updatedAt = raw.updatedAt;
  return save;
}

export function exportText(save: Save): string {
  return JSON.stringify(save);
}

export function importText(text: string, nowIso: string): { kind: 'ok'; save: Save } | { kind: 'bad' } {
  let value: unknown;
  try { value = JSON.parse(text); } catch { return { kind: 'bad' }; }
  if (!record(value)) return { kind: 'bad' };
  const save = migrate(value);
  if (!save) return { kind: 'bad' };

  // Complete profiles already passed strict validation in migrate.
  if ('updatedAt' in value) return { kind: 'ok', save };

  // Keep validated prototype stars when filling the rest of the profile.
  return { kind: 'ok', save: { ...validate(save, nowIso), stars: save.stars } };
}

const saveShape = newSave();

// The field importer also accepts historical free-form dates and fractional values.
// Normalize only damaged profiles before handing them to the strict writer.
function repairForPlay(raw: Record<string, unknown>, nowIso: string): Save {
  const save = validate(raw, nowIso);
  const whole = (n: number) => count(Math.floor(n)) ? Math.floor(n) : 0;
  if (!nonempty(save.playerId)) save.playerId = null;
  if (!timestamp(save.updatedAt)) save.updatedAt = timestamp(nowIso) ? nowIso : saveShape.updatedAt;
  save.coins = whole(save.coins);
  save.cloudVersion = whole(save.cloudVersion);
  if (!seconds(save.endlessBest)) save.endlessBest = 0;
  for (const best of Object.values(save.best)) {
    if (!seconds(best.seconds)) best.seconds = 0;
    best.kills = whole(best.kills);
  }
  const { totals, daily } = save;
  totals.runs = whole(totals.runs);
  totals.wins = Math.min(totals.runs, whole(totals.wins));
  totals.kills = whole(totals.kills);
  if (!seconds(totals.seconds)) totals.seconds = 0;
  for (const kind of ENEMY_KINDS) totals.byKind[kind] = whole(totals.byKind[kind]);
  daily.streakDay = whole(daily.streakDay);
  daily.claims = whole(daily.claims);
  if (!day(daily.lastDay)) daily.lastDay = null;
  for (const [key, date] of Object.entries(save.medals)) {
    if (!nonempty(key) || !(day(date) || timestamp(date))) delete save.medals[key];
  }
  save.seen = save.seen.filter(nonempty);
  return save;
}

type Slot = { kind: 'valid'; save: Save } | { kind: 'partial'; value: Record<string, unknown> } | { kind: 'newer' };

function readSlot(raw: string | null): Slot | undefined {
  if (raw === null) return;
  let value: unknown;
  try { value = JSON.parse(raw); } catch { return; }
  if (!record(value)) return;
  if (typeof value.v === 'number' && value.v > 2) return { kind: 'newer' };
  if ('v' in value && value.v !== 0 && value.v !== 1 && value.v !== 2) return;
  const save = migrate(value);
  if (save) return { kind: 'valid', save };
  if (Object.keys(value).some(key => key !== 'v' && Object.hasOwn(saveShape, key))) {
    return { kind: 'partial', value };
  }
  return undefined;
}

export type LoadResult = { kind: 'ok' | 'backup' | 'fresh' | 'reset'; save: Save } | { kind: 'newer' };

export function loadSave(storage: Pick<Storage, 'get'>, nowIso: string): LoadResult {
  const raw = storage.get(SAVE_KEY), copy = storage.get(BACKUP_KEY);
  const main = readSlot(raw), backup = readSlot(copy);
  if (main?.kind === 'newer' || backup?.kind === 'newer') return { kind: 'newer' };
  // Keep intact inventories and records. Repair fields only if neither copy is complete.
  if (main?.kind === 'valid') return { kind: 'ok', save: main.save };
  if (backup?.kind === 'valid') return { kind: 'backup', save: backup.save };
  if (main) return { kind: 'ok', save: repairForPlay(main.value, nowIso) };
  if (backup) return { kind: 'backup', save: repairForPlay(backup.value, nowIso) };
  return { kind: raw === null && copy === null ? 'fresh' : 'reset', save: newSave(nowIso) };
}

export type WriteResult = { kind: 'ok' } | { kind: 'failed' };

export function writeSave(storage: Pick<Storage, 'get' | 'set'>, save: Save, nowIso: string): WriteResult {
  try {
    const text = JSON.stringify({ ...save, updatedAt: nowIso });
    if (decodeSave(text).kind !== 'ok') return { kind: 'failed' };
    const raw = storage.get(SAVE_KEY), copy = storage.get(BACKUP_KEY);
    const main = readSlot(raw);
    if (main?.kind === 'newer' || readSlot(copy)?.kind === 'newer') return { kind: 'failed' };
    // Only a complete save may displace the last known good backup.
    if (raw !== null && main?.kind === 'valid') {
      storage.set(BACKUP_KEY, raw);
      if (storage.get(SAVE_KEY) !== raw || storage.get(BACKUP_KEY) !== raw) return { kind: 'failed' };
    }
    storage.set(SAVE_KEY, text);
    if (storage.get(SAVE_KEY) !== text) return { kind: 'failed' };
    save.updatedAt = nowIso;
    return { kind: 'ok' };
  } catch {
    // Browser storage can be denied or full. The saver retains the latest changes.
    return { kind: 'failed' };
  }
}
