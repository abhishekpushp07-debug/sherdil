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
