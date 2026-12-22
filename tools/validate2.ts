import { readFileSync, readdirSync } from 'node:fs';

type Tables = Readonly<Record<string, unknown>>;
type Row = Readonly<Record<string, unknown>>;
type Problem = { file: string; id: string | number; message: string };

export function loadTables(): Tables {
  const files = readdirSync('design2').filter(file => file.endsWith('.json')).sort();
  return Object.fromEntries(files.map(file => [file, JSON.parse(readFileSync(`design2/${file}`, 'utf8'))]));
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
