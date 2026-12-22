import { readFileSync, readdirSync } from 'node:fs';

type Tables = Readonly<Record<string, unknown>>;
type Row = Readonly<Record<string, unknown>>;
type Problem = { file: string; id: string | number; message: string };

export function loadTables(): Tables {
  const files = readdirSync('design2').filter(file => file.endsWith('.json')).sort();
  const tables: Record<string, unknown> = {};
  for (const file of files) {
    try {
      tables[file] = JSON.parse(readFileSync(`design2/${file}`, 'utf8'));
    } catch (error) {
      throw new Error(`${file} -: ${error instanceof Error ? error.message : error}`);
    }
  }
  return tables;
}

function isRow(value: unknown): value is Row {
  return value !== null && typeof value === 'object' && !Array.isArray(value);
}

// Each list owns its ids. Other arrays (film shots, zone timings, etc.) have no id field.
const flat = [
  'attachments.json', 'bosses.json', 'difficulty.json', 'enemies.json', 'items.json', 'missions.json',
  'people.json', 'screens.json', 'throwables.json', 'weapons.json', 'weather.json',
];
const nested: Readonly<Record<string, readonly string[]>> = {
  'ammo.json': ['types'],
  'cover.json': ['kinds'],
  'gear.json': ['gear', 'health'],
  'loot.json': ['tiers', 'containers'],
  'films.json': ['endings'],
  'scorecard.json': ['groups', 'factors'],
};

function validId(file: string, id: unknown): id is string | number {
  return file === 'missions.json' ? Number.isFinite(id) : typeof id === 'string' && id.trim().length > 0;
}

export function checkIds(tables: Tables): Problem[] {
  const problems: Problem[] = [];
  for (const [file, data] of Object.entries(tables)) {
    for (const key of nested[file] ?? (flat.includes(file) || Array.isArray(data) ? [''] : [])) {
      const rows: unknown = key === '' ? data : isRow(data) ? data[key] : undefined;
      if (!Array.isArray(rows)) {
        problems.push({ file, id: key, message: 'expected a list' });
        continue;
      }
      const seen = new Set<string | number>();
      rows.forEach((row: unknown, index) => {
        const id = isRow(row) ? row.id : undefined;
        const where = `${key}[${index}]`;
        if (!validId(file, id)) problems.push({ file, id: where, message: 'missing or invalid id' });
        else if (seen.has(id)) problems.push({ file, id, message: `duplicate id in ${where}` });
        else seen.add(id);
      });
    }
  }
  return problems;
}

function rows(data: unknown): Row[] {
  return Array.isArray(data) ? data.filter(isRow) : [];
}

function keys(value: unknown): string[] {
  return isRow(value) ? Object.keys(value) : [];
}

export function checkRefs(tables: Tables): Problem[] {
  const problems: Problem[] = [];
  const ids = (file: string) => new Set(rows(tables[file]).map(row => row.id));
  const weapons = ids('weapons.json');
  const items = ids('items.json');
  const enemies = ids('enemies.json');
  const bosses = ids('bosses.json');
  const people = ids('people.json');
  const ammo = tables['ammo.json'];
  const calibres = new Set(isRow(ammo) ? keys(ammo.calibres) : []);

  function check(file: string, row: Row, field: string, target: ReadonlySet<unknown>, shape: 'one' | 'list' | 'keys' = 'one') {
    const value = row[field];
    const id = validId(file, row.id) ? row.id : field;
    if ((shape === 'list' && !Array.isArray(value)) || (shape === 'keys' && !isRow(value))) {
      problems.push({ file, id, message: `invalid ${field}, expected ${shape === 'list' ? 'a list' : 'an object'}` });
      return;
    }
    const refs: unknown[] = shape === 'keys' ? keys(value) : shape === 'list' && Array.isArray(value) ? value : [value];
    for (const ref of refs) {
      if (typeof ref !== 'string' || !target.has(ref)) {
        problems.push({ file, id, message: `${field} refers to unknown id ${JSON.stringify(ref)}` });
      }
    }
  }

  for (const row of rows(tables['attachments.json'])) check('attachments.json', row, 'fits', weapons, 'list');
  for (const row of rows(tables['enemies.json'])) check('enemies.json', row, 'weapon', weapons);
  for (const row of rows(tables['weapons.json'])) {
    if (row.cal !== null) check('weapons.json', row, 'cal', calibres);
  }
  const cover = tables['cover.json'];
  if (isRow(cover)) {
    const materials = new Set(keys(cover.materials));
    for (const row of rows(cover.kinds)) check('cover.json', row, 'material', materials);
  }
  const loot = tables['loot.json'];
  if (isRow(loot)) check('loot.json', loot, 'airdrop', items, 'list');
  for (const row of rows(tables['missions.json'])) {
    check('missions.json', row, 'enemies', enemies, 'keys');
    if (row.boss !== null) check('missions.json', row, 'boss', bosses);
    check('missions.json', row, 'radio', people, 'list');
  }
  return problems;
}

function finite(value: unknown): value is number {
  return typeof value === 'number' && Number.isFinite(value);
}

const bounds = {
  '0..1': (v: number) => v >= 0 && v <= 1,
  '0..3': (v: number) => v >= 0 && v <= 3,
  '>= 0': (v: number) => v >= 0,
  '>= 1': (v: number) => v >= 1,
  '> 0': (v: number) => v > 0,
};
const ranges: Record<string, Record<string, keyof typeof bounds>> = {
  'weapons.json': { acc: '0..1', head: '0..1', weight: '>= 0' },
  'items.json': { weight: '>= 0', stack: '>= 1' },
  'enemies.json': { hp: '> 0', vest: '0..3' },
  'difficulty.json': { enemy_damage: '> 0', reaction: '> 0', skill: '> 0', numbers: '> 0' },
  'weather.json': { vision: '0..1', sound: '0..1', stamina: '0..1' },
};

export function checkRanges(tables: Tables): Problem[] {
  const problems: Problem[] = [];
  for (const [file, rules] of Object.entries(ranges)) {
    for (const row of rows(tables[file])) {
      const id = validId(file, row.id) ? row.id : '?';
      for (const [field, bound] of Object.entries(rules)) {
        const value = row[field];
        if (!finite(value) || !bounds[bound](value)) {
          problems.push({ file, id, message: `${field} must be a finite number ${bound}` });
        }
      }
      if (file === 'weapons.json' && (!finite(row.r_opt) || !finite(row.r_max) || row.r_opt > row.r_max)) {
        problems.push({ file, id, message: 'expected finite ranges with r_opt <= r_max' });
      }
    }
  }
  return problems;
}

function main(): void {
  let tables: Tables;
  try {
    tables = loadTables();
  } catch (error) {
    console.error(error instanceof Error ? error.message : error);
    process.exitCode = 1;
    return;
  }
  const objects = ['economy.json', 'player.json', 'progress.json', 'royale.json', 'senses.json', 'view.json'];
  const problems: Problem[] = [];
  for (const file of [...flat, ...Object.keys(nested), ...objects]) {
    if (!Object.hasOwn(tables, file)) problems.push({ file, id: '-', message: 'missing table' });
    else if (objects.includes(file) && !isRow(tables[file])) problems.push({ file, id: '-', message: 'expected an object' });
  }
  problems.push(...checkIds(tables), ...checkRefs(tables), ...checkRanges(tables));
  for (const { file, id, message } of problems) console.error(`${file} ${id}: ${message}`);
  if (problems.length) process.exitCode = 1;
  else console.log(`validate2: ${Object.keys(tables).length} tables OK`);
}

if (import.meta.main) main();
