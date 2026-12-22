import { WEAPONS } from '../core/data/arsenal.ts';
import { must } from '../core/geom.ts';
import type { Choice, PassiveId, SaathiKind, WeaponId, World } from '../core/types.ts';

type Metric = 'damage' | 'wait' | 'count' | 'area' | 'pierce' | 'range' | 'guard' | 'maxhp' | 'regen' | 'heal' | 'power';

export type CardNumber = {
  key: `card.num.${Metric}`;
  from?: number;
  to: number;
  unit?: '%' | 's';
};

type CardTag = { kind: 'new' } | { kind: 'level'; level: number } | { kind: 'heal' };

export type CardView = {
  icon: WeaponId | PassiveId | SaathiKind | 'squad' | 'heal';
  nameKey: string;
  tag: CardTag;
  textKey: string;
  numbers: CardNumber[];
};

function upgradeTag(level: number): CardTag {
  return level === 1 ? { kind: 'new' } : { kind: 'level', level };
}

const WEAPON_METRICS = [
  ['damage', 'damage'], ['wait', 'cooldown'], ['count', 'count'], ['area', 'area'], ['pierce', 'pierce'],
] as const;

function weaponNumbers(id: WeaponId, current: number, next: number): CardNumber[] {
  const levels = WEAPONS[id].levels;
  const before = current > 0 ? must(levels[current - 1], `${id} level ${current}`) : undefined;
  const after = must(levels[next - 1], `${id} level ${next}`);
  const rows: CardNumber[] = [];
  for (const [metric, stat] of before ? WEAPON_METRICS : WEAPON_METRICS.slice(0, 3)) {
    const from = before?.[stat];
    const to = after[stat];
    if (from === to) continue;
    const row: CardNumber = { key: `card.num.${metric}`, to };
    if (from !== undefined) row.from = from;
    if (metric === 'wait') row.unit = 's';
    rows.push(row);
  }
  return rows;
}

export function describe(choice: Choice, world: World): CardView {
  switch (choice.kind) {
    case 'weapon':
      return {
        icon: choice.id, nameKey: `card.name.${choice.id}`, tag: upgradeTag(choice.toLevel),
        textKey: `card.${choice.id}`, numbers: weaponNumbers(choice.id, world.p.weapons[choice.id], choice.toLevel),
      };
    case 'passive':
      return {
        icon: choice.id, nameKey: `card.name.${choice.id}`, tag: upgradeTag(choice.toLevel),
        textKey: `card.${choice.id}`, numbers: [],
      };
    case 'saathi':
      if (choice.add) return {
        icon: choice.add, nameKey: `card.name.saathi.${choice.add}`, tag: { kind: 'new' },
        textKey: `card.saathi.${choice.add}`, numbers: [],
      };
      return {
        icon: 'squad', nameKey: 'card.name.squad', tag: { kind: 'level', level: choice.toLevel },
        textKey: 'card.saathi.up', numbers: [],
      };
    case 'heal':
      return {
        icon: 'heal', nameKey: 'card.name.heal', tag: { kind: 'heal' }, textKey: 'card.heal', numbers: [],
      };
  }
}
