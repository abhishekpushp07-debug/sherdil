import { readFileSync } from 'node:fs';
import { basename } from 'node:path';
import { MAX_WEAPON_LEVEL, VIEW, WEAPONS } from '../src/core/data/arsenal.ts';
import { ENEMIES } from '../src/core/data/enemies.ts';
import { ENDLESS, MISSIONS, STAR_UNLOCKS } from '../src/core/data/missions.ts';
import { STRINGS } from '../src/core/data/strings.ts';
import type { EnemyDef, EnemyKind, MissionDef, Reward, WeaponDef, WeaponId } from '../src/core/types.ts';

export type Problem = { table: string; id: string | number; message: string };
type Report = (message: string) => void;

function checkRows<Row>(
  table: string, rows: readonly Row[], identify: (row: Row) => Problem['id'],
  check: (row: Row, report: Report) => void,
): Problem[] {
  const problems: Problem[] = [];
  for (const row of rows) {
    const id = identify(row);
    check(row, (message) => problems.push({ table, id, message }));
  }
  return problems;
}

export function formatProblem(problem: Problem): string {
  return `${problem.table}[${problem.id}]: ${problem.message}`.replace(/[\r\n]+/g, ' ');
}

export function checkWeapons(weapons: Readonly<Record<WeaponId, WeaponDef>>): Problem[] {
  return checkRows('weapons', Object.values(weapons), (weapon) => weapon.id, (weapon, report) => {
    if (weapon.levels.length !== MAX_WEAPON_LEVEL) {
      report(`expected ${MAX_WEAPON_LEVEL} levels, found ${weapon.levels.length}`);
    }
    for (const [index, level] of weapon.levels.entries()) {
      const previous = weapon.levels[index - 1];
      if (!previous) continue;
      const name = `${weapon.id} level ${index + 1}`;
      for (const stat of ['damage', 'count', 'area', 'pierce'] as const) {
        if (level[stat] < previous[stat]) report(`${name} ${stat} decreased from ${previous[stat]} to ${level[stat]}`);
      }
      if (level.cooldown > previous.cooldown) {
        report(`${name} cooldown increased from ${previous.cooldown} to ${level.cooldown}`);
      }
    }
  });
}

export function checkEnemies(enemies: Readonly<Record<EnemyKind, EnemyDef>>): Problem[] {
  return checkRows('enemies', Object.values(enemies), (enemy) => enemy.kind, (enemy, report) => {
    for (const stat of ['hp', 'radius'] as const) {
      const value = enemy[stat];
      if (!Number.isFinite(value) || value <= 0) report(`${stat} must be positive and finite, found ${value}`);
    }
    if (enemy.speed < 0) report(`speed must be non-negative, found ${enemy.speed}`);
  });
}

function insideMap(point: MissionDef['start'], size: MissionDef['size']): boolean {
  return point.x >= 0 && point.x <= size.w && point.y >= 0 && point.y <= size.h;
}

function checkTimes(entries: readonly { readonly t: number }[], kind: 'drop' | 'radio', report: Report): void {
  for (const [index, entry] of entries.entries()) {
    const name = `${kind} ${index + 1}`;
    if (kind === 'drop' && entry.t < 0) report(`${name} time must be non-negative, found ${entry.t}`);
    const previous = entries[index - 1];
    if (previous && entry.t < previous.t) report(`${name} time ${entry.t} is before ${previous.t}`);
  }
}

export function checkMissions(missions: readonly MissionDef[], strings: Readonly<typeof STRINGS> = STRINGS): Problem[] {
  return checkRows('missions', missions, (mission) => mission.id, (mission, report) => {
    const checkPoint = (name: string, point: MissionDef['start']): void => {
      if (!insideMap(point, mission.size)) report(`${name} (${point.x}, ${point.y}) lies outside the map`);
    };
    checkPoint('start', mission.start);
    for (const [index, obstacle] of mission.obstacles.entries()) {
      checkPoint(`obstacle ${index + 1} centre`, obstacle.pos);
    }
    for (const [index, box] of mission.boxes.entries()) checkPoint(`box ${index + 1}`, box.pos);
    for (const [index, enemy] of mission.placed.entries()) checkPoint(`placed enemy ${index + 1}`, enemy.pos);

    const { objective } = mission;
    switch (objective.kind) {
      case 'deliver':
        for (const [index, stop] of objective.stops.entries()) checkPoint(`delivery stop ${index + 1}`, stop);
        break;
      case 'rescue':
        for (const [index, casualty] of objective.casualties.entries()) checkPoint(`casualty ${index + 1}`, casualty);
        checkPoint('rescue base', objective.base);
        break;
      case 'hold': {
        const { x, y, w, h } = objective.zone;
        if (!insideMap({ x, y }, mission.size) || !insideMap({ x: x + w, y: y + h }, mission.size)) {
          report(`hold zone (${x}, ${y}, ${w}, ${h}) lies outside the map`);
        }
        break;
      }
      case 'climb':
        if (!(objective.summitY >= 0 && objective.summitY <= mission.size.h)) {
          report(`summit height ${objective.summitY} lies outside the map`);
        }
        break;
      case 'survive':
      case 'destroy':
      case 'boss':
        break;
    }
    for (const [index, wave] of mission.waves.entries()) {
      const name = `wave ${index + 1}`;
      if (!(wave.from < wave.to)) report(`${name} from ${wave.from} must be below to ${wave.to}`);
      if (!(wave.every > 0)) report(`${name} every must be positive, found ${wave.every}`);
      if (!(wave.batch >= 1)) report(`${name} batch must be at least one, found ${wave.batch}`);
    }
    checkTimes(mission.drops, 'drop', report);
    checkTimes(mission.radio, 'radio', report);
    for (const line of mission.radio) {
      const row = Object.hasOwn(strings, line.key) ? strings[line.key] : undefined;
      if (!row) {
        report(`radio key ${line.key} is missing from strings`);
        continue;
      }
      const blank = [0, 1, 2].find((index) => !row[index]?.trim());
      if (blank !== undefined) report(`radio key ${line.key} has a blank translation in slot ${blank + 1}`);
    }
    if (mission.id !== ENDLESS.id) {
      for (const stat of ['seconds', 'kills', 'hpLoss'] as const) {
        const value = mission.par[stat];
        if (!(value > 0)) report(`par ${stat} must be positive, found ${value}`);
      }
    }
  });
}

export function checkUnlocks(unlocks: typeof STAR_UNLOCKS, missions: readonly MissionDef[]): Problem[] {
  const maximum = missions.filter((mission) => mission.id !== ENDLESS.id).length * 3;
  const problems: Problem[] = [];
  for (const [index, { stars }] of unlocks.entries()) {
    const report = (message: string): void => { problems.push({ table: 'star unlocks', id: stars, message }); };
    if (!Number.isInteger(stars) || stars <= 0) {
      report(`threshold must be a positive whole number, found ${stars}`);
      continue;
    }
    if (stars > maximum) report(`threshold ${stars} exceeds the maximum of ${maximum} stars`);
    const previous = unlocks[index - 1];
    if (previous && stars <= previous.stars) report(`threshold ${stars} must be greater than ${previous.stars}`);
  }
  return problems;
}

const EARLY_REWARDS: readonly Reward[] = [
  { kind: 'weapon', id: 'lmg' },
  { kind: 'weapon', id: 'grenade' },
  { kind: 'weapon', id: 'mortar' },
  { kind: 'saathi', kinds: ['rifle'] },
  { kind: 'saathi', kinds: ['marksman'] },
  { kind: 'weapon', id: 'bayonet' },
  { kind: 'weapon', id: 'bofors' },
  { kind: 'passive', id: 'jacket' },
  { kind: 'saathi', kinds: ['gunner', 'medic'] },
  { kind: 'mode', id: 'endless' },
];
const EXPECTED_STAR_REWARDS: typeof STAR_UNLOCKS = [
  { stars: 6, reward: { kind: 'weapon', id: 'sniper' } },
  { stars: 10, reward: { kind: 'passive', id: 'helmet' } },
  { stars: 14, reward: { kind: 'passive', id: 'dawai' } },
];

function rewardName(reward: Reward | undefined): string {
  if (!reward) return 'missing';
  if (reward.kind === 'coins') return `${reward.amount} coins`;
  if (reward.kind === 'saathi') return `saathi ${JSON.stringify(reward.kinds)}`;
  return `${reward.kind} ${reward.id}`;
}

export function checkRewards(missions: readonly MissionDef[], unlocks: typeof STAR_UNLOCKS = STAR_UNLOCKS): Problem[] {
  const problems: Problem[] = [];
  for (const [index, reward] of EARLY_REWARDS.entries()) {
    const id = index + 1;
    const expected = rewardName(reward);
    const found = rewardName(missions.find((mission) => mission.id === id)?.reward);
    if (expected !== found) problems.push({ table: 'mission rewards', id, message: `expected ${expected}, found ${found}` });
  }
  for (let id = 11; id <= 20; id++) {
    const reward = missions.find((mission) => mission.id === id)?.reward;
    if (reward?.kind !== 'coins' || !Number.isFinite(reward.amount) || reward.amount <= 0) {
      problems.push({ table: 'mission rewards', id, message: `expected a positive coin reward, found ${rewardName(reward)}` });
    }
  }
  for (const { stars, reward } of EXPECTED_STAR_REWARDS) {
    const expected = rewardName(reward);
    const found = rewardName(unlocks.find((unlock) => unlock.stars === stars)?.reward);
    if (expected !== found) problems.push({ table: 'star rewards', id: stars, message: `expected ${expected}, found ${found}` });
  }
  for (const { stars, reward } of unlocks) {
    if (!EXPECTED_STAR_REWARDS.some((expected) => expected.stars === stars)) {
      problems.push({ table: 'star rewards', id: stars, message: `unexpected reward ${rewardName(reward)}` });
    }
  }
  return problems;
}

export function loadDenyWords(): string[] {
  const file = readFileSync(new URL('../docs/DENY_WORDS.txt', import.meta.url), 'utf8');
  return file.split(/\r?\n/).map((line) => line.trim()).filter((line) => line && !line.startsWith('#'));
}

const foldedWord = (word: string): string => word.normalize('NFC').toLowerCase();

export function checkStrings(strings: Readonly<Record<string, unknown>>, denyWords: readonly string[] = []): Problem[] {
  const denied = new Set(denyWords.map(foldedWord));
  return checkRows('strings', Object.entries(strings), ([key]) => key, ([, row], report) => {
    if (!Array.isArray(row)) {
      report('expected an array of 3 language entries');
      return;
    }
    const texts: readonly unknown[] = row;
    if (texts.length !== 3) report(`expected 3 language entries, found ${texts.length}`);
    for (const [index, text] of texts.entries()) {
      if (typeof text !== 'string' || text.trim() === '') {
        report(`language ${index + 1} must contain non-empty text`);
        continue;
      }
      if (denied.size === 0) continue;
      for (const word of text.match(/[\p{L}\p{M}]+/gu) ?? []) {
        if (denied.has(foldedWord(word))) report(`language ${index + 1} contains denied word "${word}"`);
      }
    }
  });
}

type DesignRow = Readonly<Record<string, unknown>>;

function isDesignRow(value: unknown): value is DesignRow {
  return value !== null && typeof value === 'object' && !Array.isArray(value);
}

function hasText(value: unknown): value is string {
  return typeof value === 'string' && value.trim() !== '';
}

function finiteNumber(value: unknown): value is number {
  return typeof value === 'number' && Number.isFinite(value);
}

function checkDesignRows(
  file: string, data: unknown, check: (row: DesignRow, report: Report, index: number) => void, group?: string,
): Problem[] {
  if (!Array.isArray(data)) return [{ table: file, id: group ?? 'file', message: 'expected a list' }];
  const rows: readonly unknown[] = data;
  const problems: Problem[] = [];
  for (const [index, row] of rows.entries()) {
    const id = group === undefined ? index + 1 : `${group} ${index + 1}`;
    const report = (message: string): void => { problems.push({ table: file, id, message }); };
    if (isDesignRow(row)) check(row, report, index);
    else report('expected an object');
  }
  return problems;
}

function requireText(row: DesignRow, fields: readonly string[], report: Report): void {
  for (const field of fields) {
    if (!hasText(row[field])) report(`${field} must contain non-empty text`);
  }
}

function checkUnique(row: DesignRow, field: 'id' | 'name', seen: Set<string>, report: Report): void {
  const value = row[field];
  if (!hasText(value)) {
    report(`${field} must contain non-empty text`);
    return;
  }
  if (seen.has(value)) report(`${field} ${value} repeats`);
  seen.add(value);
}

function requireNonNegative(row: DesignRow, fields: readonly string[], report: Report): void {
  for (const field of fields) {
    const value = row[field];
    if (!finiteNumber(value) || value < 0) report(`${field} must be non-negative and finite`);
  }
}

const DAILY_COINS = [100, 150, 200, 250, 300, 400, 700] as const;

function checkDaily(file: string, data: unknown): Problem[] {
  const problems = checkDesignRows(file, data, (row, report, index) => {
    const coins = DAILY_COINS[index];
    if (coins === undefined) return;
    const day = index + 1;
    if (row.day !== day) report(`expected day ${day}, found ${String(row.day)}`);
    if (row.coins !== coins) report(`day ${day} must award ${coins} coins, found ${String(row.coins)}`);
  });
  if (Array.isArray(data) && data.length !== DAILY_COINS.length) {
    problems.push({ table: file, id: 'file', message: `expected ${DAILY_COINS.length} days, found ${data.length}` });
  }
  return problems;
}

function checkShop(file: string, data: unknown): Problem[] {
  if (!isDesignRow(data)) return [{ table: file, id: 'file', message: 'expected an object with shop groups' }];
  return ['uniforms', 'guns', 'helmets'].flatMap((group) => {
    const seen = new Set<string>();
    return checkDesignRows(file, data[group], (row, report) => {
      checkUnique(row, 'id', seen, report);
      requireNonNegative(row, ['coins', 'stars'], report);
    }, group);
  });
}

const SCREEN_KINDS = new Set(['text', 'icon', 'button', 'panel', 'bar', 'list']);

function checkScreens(file: string, data: unknown): Problem[] {
  const seen = new Set<string>();
  return checkDesignRows(file, data, (row, report) => {
    checkUnique(row, 'id', seen, report);
    if (!Array.isArray(row.elements)) {
      report('elements must be a list');
      return;
    }
    const elements: readonly unknown[] = row.elements;
    for (const [index, element] of elements.entries()) {
      const label = `element ${index + 1}`;
      if (!isDesignRow(element)) {
        report(`${label} must be an object`);
        continue;
      }
      const { kind, x, y, w, h } = element;
      if (typeof kind !== 'string' || !SCREEN_KINDS.has(kind)) report(`${label} has an unsupported kind`);
      if (!finiteNumber(x) || !finiteNumber(y) || !finiteNumber(w) || !finiteNumber(h)) {
        report(`${label} box must have finite coordinates and size`);
      } else if (x < 0 || y < 0 || w < 0 || h < 0 || x + w > VIEW.w || y + h > VIEW.h) {
        report(`${label} box (${x}, ${y}, ${w}, ${h}) lies outside ${VIEW.w} by ${VIEW.h}`);
      }
    }
  });
}

export function checkDesign(file: string, data: unknown): Problem[] {
  switch (basename(file)) {
    case 'animations.json':
      return checkDesignRows(file, data, (row, report) => requireText(row, ['name', 'exactly'], report));
    case 'boards.json':
      return checkDesignRows(file, data, (row, report) => requireText(row, ['board', 'rule', 'value'], report));
    case 'music.json':
      return checkDesignRows(file, data, (row, report) => {
        requireText(row, ['name', 'where', 'layers'], report);
        if (!finiteNumber(row.bpm) || row.bpm <= 0) report('bpm must be positive and finite');
        if (!Array.isArray(row.notes) || row.notes.length === 0 || !row.notes.every(finiteNumber)) {
          report('notes must be a non-empty list of finite numbers');
        }
      });
    case 'daily.json':
      return checkDaily(file, data);
    case 'medals.json': {
      const seen = new Set<string>();
      return checkDesignRows(file, data, (row, report) => {
        checkUnique(row, 'id', seen, report);
        requireText(row, ['name', 'how'], report);
        requireNonNegative(row, ['coins'], report);
      });
    }
    case 'shop.json':
      return checkShop(file, data);
    case 'screens.json':
      return checkScreens(file, data);
    case 'sfx.json': {
      const seen = new Set<string>();
      return checkDesignRows(file, data, (row, report) => {
        checkUnique(row, 'name', seen, report);
        requireText(row, ['when', 'wave'], report);
        for (const field of ['from', 'to'] as const) {
          if (!finiteNumber(row[field])) report(`${field} must be finite`);
        }
        for (const field of ['secs', 'maxPerSecond'] as const) {
          const value = row[field];
          if (!finiteNumber(value) || value <= 0) report(`${field} must be positive and finite`);
        }
        if (!finiteNumber(row.gain) || row.gain <= 0 || row.gain > 1) report('gain must be above zero and at most one');
      });
    }
    default:
      return [{ table: file, id: 'file', message: 'no validation rules for this design file' }];
  }
}

const designTables = ['animations', 'boards', 'music', 'daily', 'medals', 'shop', 'screens', 'sfx'];

function validateFile(name: string): Problem[] {
  const file = `design/${name}.json`;
  let data: unknown;
  try {
    data = JSON.parse(readFileSync(new URL(`../${file}`, import.meta.url), 'utf8'));
  } catch (error) {
    return [{ table: file, id: 'file', message: String(error) }];
  }
  return checkDesign(file, data);
}

export function validateAll(): Problem[] {
  const problems = [
    ...checkWeapons(WEAPONS), ...checkEnemies(ENEMIES), ...checkMissions([...MISSIONS, ENDLESS]),
    ...checkUnlocks(STAR_UNLOCKS, MISSIONS), ...checkRewards(MISSIONS),
    ...designTables.flatMap(validateFile),
  ];
  let denyWords: string[] = [];
  try {
    denyWords = loadDenyWords();
    if (!denyWords.length) problems.push({ table: 'docs/DENY_WORDS.txt', id: 'file', message: 'empty deny list' });
  } catch (error) {
    problems.push({ table: 'docs/DENY_WORDS.txt', id: 'file', message: String(error) });
  }
  return problems.concat(checkStrings(STRINGS, denyWords));
}

function main(): void {
  const problems = validateAll();
  for (const problem of problems) console.log(formatProblem(problem));
  if (problems.length) process.exitCode = 1;
  else console.log('data ok');
}

if (import.meta.main) main();
