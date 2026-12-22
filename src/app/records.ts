import { ENEMY_KINDS } from '../core/data/enemies.ts';
import { ENDLESS, MISSIONS } from '../core/data/missions.ts';
import type { Storage } from '../platform/storage.ts';
import type { Board, BoardQuery, BoardRow, Net } from '../platform/net.ts';
import { boardFor } from './boards.ts';
import { totalStars, unlocked, wonIds } from './progress.ts';
import { checkPlayerName, type Save } from './save.ts';

export function campaignRecords(save: Pick<Save, 'stars' | 'best'>) {
  const won = new Set(wonIds(save));
  const chapters = ([1, 2] as const).map((part) => {
    const missions = MISSIONS.filter((mission) => mission.part === part).map(({ id }) => {
      const best = save.best[id];
      return {
        id,
        stars: save.stars[id] ?? 0,
        unlocked: unlocked(save, id),
        bestSeconds: best?.seconds || null,
        bestKills: best?.kills ?? null,
      };
    });
    return {
      part,
      missions,
      stars: missions.reduce((total, mission) => total + mission.stars, 0),
      maxStars: missions.length * 3,
      missionsWon: missions.filter(({ id }) => won.has(id)).length,
      missionCount: missions.length,
    };
  });
  return {
    stars: totalStars(save),
    maxStars: MISSIONS.length * 3,
    missionsWon: won.size,
    missionCount: MISSIONS.length,
    chapters,
  };
}

export function lifetimeRecords({ totals: { runs, wins, kills, seconds } }: Pick<Save, 'totals'>) {
  if (runs === 0) return { runs, wins, kills, seconds: null, winPercent: null };
  return { runs, wins, kills, seconds, winPercent: Math.round((wins / runs) * 100) };
}

export function formatPlayTime(seconds: number | null): string | null {
  if (seconds === null) return null;
  const elapsed = Math.floor(seconds);
  const hours = Math.floor(elapsed / 3600);
  const minutes = Math.floor((elapsed % 3600) / 60);
  const remainder = String(elapsed % 60).padStart(2, '0');
  return hours > 0 ? `${hours}:${String(minutes).padStart(2, '0')}:${remainder}` : `${minutes}:${remainder}`;
}

export function killBreakdown({ totals: { byKind } }: Pick<Save, 'totals'>) {
  return ENEMY_KINDS.map((kind) => ({ kind, kills: byKind[kind] }));
}

type EndlessRecord = { unlocked: false; bestSeconds: null } | { unlocked: true; bestSeconds: number | null };

export function endlessRecords(save: Pick<Save, 'stars' | 'endlessBest'>): EndlessRecord {
  if (!unlocked(save, ENDLESS.id)) return { unlocked: false, bestSeconds: null };
  return { unlocked: true, bestSeconds: save.endlessBest || null };
}

export const BOARD_TABS = ['time', 'kills', 'endless', 'stars'] as const;
export type BoardTab = typeof BOARD_TABS[number];
export type BoardChoice = number | 'week' | 'all';

export const BOARD_CHOICES: Readonly<Record<BoardTab, readonly BoardChoice[]>> = {
  time: MISSIONS.filter(m => boardFor(m) === 'time').map(m => m.id),
  kills: MISSIONS.filter(m => boardFor(m) === 'kills').map(m => m.id),
  endless: ['week', 'all'],
  stars: [0],
};

export function boardQuery(tab: BoardTab, choice: BoardChoice, today: string) {
  const board: Board = tab === 'endless' && choice === 'week' ? 'endless_week' : tab;
  const mission = tab === 'stars' ? 0 : tab === 'endless' ? ENDLESS.id : Number(choice);
  let week = '1970-01-05';
  if (board === 'endless_week') {
    // today is already an IST day. UTC calendar arithmetic avoids applying
    // the device's time zone or daylight-saving transitions a second time.
    const monday = new Date(today + 'T00:00:00Z');
    monday.setUTCDate(monday.getUTCDate() - (monday.getUTCDay() + 6) % 7);
    week = monday.toISOString().slice(0, 10);
  }
  return { board, mission, week };
}

export function formatBoardTime(seconds: number | string): string {
  const tenths = Math.round(Number(seconds) * 10);
  if (!Number.isSafeInteger(tenths) || tenths < 0) return '–';
  const sec = String(Math.floor(tenths % 600 / 10)).padStart(2, '0');
  return `${Math.floor(tenths / 600)}:${sec}.${tenths % 10}`;
}

export function formatKills(value: number | string): string {
  const count = Number(value);
  if (!Number.isSafeInteger(count) || count < 0) return '–';
  let text = String(count);
  for (let i = text.length - 3; i > 0; i -= 2) text = text.slice(0, i) + ',' + text.slice(i);
  return text;
}

export function formatValue(tab: BoardTab, value: number | string): string {
  if (tab === 'kills') return formatKills(value);
  if (tab === 'stars') return `${Number(value)}/${MISSIONS.length * 3}`;
  return formatBoardTime(value);
}

const cacheKey = 'sher-choti-boards-v1';
type BoardStorage = Pick<Storage, 'get' | 'set'>;
type Snapshot = { rows: readonly BoardRow[]; time: number };
type Entry = Snapshot & { key: string };

function queryKey({ board, mission, week }: BoardQuery): string {
  return `${board}:${mission}:${week}`;
}

function numeric(value: unknown): number {
  if (typeof value === 'number') return value;
  return typeof value === 'string' && value.trim() ? Number(value) : NaN;
}

// Only the public columns survive, even if the transport supplies more.
function publicRows(value: unknown): BoardRow[] | undefined {
  if (!Array.isArray(value)) return;
  const rows: BoardRow[] = [];
  for (const row of value.slice(0, 50)) {
    if (!row || typeof row.name !== 'string' || !row.name.trim() || Array.from(row.name).length > 16) return;
    const place = numeric(row.place), score = numeric(row.value);
    if (!Number.isSafeInteger(place) || place < 1 || !Number.isFinite(score) || score < 0) return;
    rows.push({ place, name: row.name, value: score });
  }
  return rows;
}

function entries(storage: Pick<Storage, 'get'>): Entry[] {
  const result: Entry[] = [];
  try {
    const data: unknown = JSON.parse(storage.get(cacheKey) ?? '[]');
    if (Array.isArray(data)) for (const entry of data.slice(0, 30)) {
      if (typeof entry?.key !== 'string' || !Number.isFinite(entry.time) || entry.time < 0) continue;
      const rows = publicRows(entry.rows);
      if (rows) result.push({ key: entry.key, rows, time: entry.time });
    }
  } catch { /* Offline without a readable list. */ }
  return result;
}

export function readCache(storage: Pick<Storage, 'get'>, query: BoardQuery): Snapshot | undefined {
  const key = queryKey(query);
  const hit = entries(storage).find(entry => entry.key === key);
  return hit ? { rows: hit.rows, time: hit.time } : undefined;
}

export function writeCache(storage: BoardStorage, query: BoardQuery, rows: readonly BoardRow[], time: number): void {
  const key = queryKey(query), list = publicRows(rows);
  if (!list || !Number.isFinite(time) || time < 0) return;
  const older = entries(storage).filter(entry => entry.key !== key).slice(0, 29);
  try {
    storage.set(cacheKey, JSON.stringify([{ key, rows: list, time }, ...older]));
  } catch { /* A full cache cannot prevent a fresh board from opening. */ }
}

export type BoardView = ({ source: 'fresh' | 'cached' } & Snapshot)
  | { source: 'none' | 'loading'; rows: readonly BoardRow[]; time: null };

function fallback(storage: BoardStorage, query: BoardQuery, empty: 'none' | 'loading'): BoardView {
  const prior = readCache(storage, query);
  return prior ? { source: 'cached', ...prior } : { source: empty, rows: [], time: null };
}

export async function loadBoard(
  query: BoardQuery, net: Pick<Net, 'board'>, storage: BoardStorage, now: number,
  active?: () => boolean,
): Promise<BoardView> {
  try {
    const answer = await net.board({ ...query, limit: 50 });
    const rows = answer.kind === 'ok' && publicRows(answer.rows);
    if (rows) {
      if (!active || active()) writeCache(storage, query, rows, now);
      return { source: 'fresh', rows, time: now };
    }
  } catch { /* A rejected transport is equivalent to an offline result. */ }
  return fallback(storage, query, 'none');
}

export function newChoices(): Record<BoardTab, BoardChoice> {
  return { time: BOARD_CHOICES.time[0]!, kills: BOARD_CHOICES.kills[0]!, endless: 'week', stars: 0 };
}

export function step(tab: BoardTab, choice: BoardChoice, direction: 1 | -1): BoardChoice {
  const choices = BOARD_CHOICES[tab], index = choices.indexOf(choice);
  return choices[index < 0 ? 0 : (index + direction + choices.length) % choices.length]!;
}

export function ownValue(
  save: Pick<Save, 'stars' | 'best' | 'endlessBest'>, tab: BoardTab, choice: BoardChoice,
): number | null {
  if (tab === 'stars') return totalStars(save);
  if (tab === 'endless') return choice === 'all' ? save.endlessBest || null : null;
  if (typeof choice !== 'number') return null;
  const best = save.best[choice];
  if (tab === 'kills') return best?.kills ?? null;
  return (save.stars[choice] ?? 0) > 0 ? best?.seconds || null : null;
}

export function ownRow(rows: readonly BoardRow[], name: string, value: number | null) {
  const match = value === null ? undefined : rows.find(row => row.name === name && row.value === value);
  return { name, value, place: match?.place ?? null };
}

// A newer tab or a closed screen invalidates both the pending paint and
// its cache write. This also covers revisiting the same board mid-request.
export function boardLoader(net: Pick<Net, 'board'>, storage: BoardStorage) {
  let serial = 0;
  let view: BoardView = { source: 'none', rows: [], time: null };
  return {
    get view(): BoardView { return view; },
    async open(query: BoardQuery, now: number): Promise<void> {
      const request = ++serial;
      view = fallback(storage, query, 'loading');
      const answer = await loadBoard(query, net, storage, now, () => request === serial);
      if (request === serial) view = answer;
    },
    close(): void {
      serial++;
      view = { source: 'none', rows: [], time: null };
    },
  };
}

export { checkPlayerName };

type RenameResult = { kind: 'ok'; save: Save } | { kind: 'length' | 'notAllowed' | 'failed' };

export function renamePlayer(
  save: Save, text: string, persist: (next: Save) => boolean, net: Pick<Net, 'setName'>, reload: () => void,
): RenameResult {
  const checked = checkPlayerName(text);
  if (checked.kind !== 'ok') return checked;
  const next = { ...save, name: checked.name };
  try {
    if (!persist(next)) return { kind: 'failed' };
  } catch { return { kind: 'failed' }; }

  // Only the accepted display name leaves this function. Offline replies
  // never roll back the confirmed local change.
  async function offer(name: string) {
    try {
      if ((await net.setName(name)).kind === 'ok') await reload();
    } catch { /* The locally stored name remains authoritative. */ }
  }
  void offer(checked.name);
  return { kind: 'ok', save: next };
}
