import { PASSIVES, SAATHI, WEAPONS } from '../core/data/arsenal.ts';
import { must } from '../core/geom.ts';
import type { Choice, PassiveId, Player, SaathiKind, WeaponId, World } from '../core/types.ts';
import { numberText } from './format.ts';

type Metric = 'damage' | 'wait' | 'count' | 'area' | 'pierce' | 'range' | 'guard' | 'maxhp' | 'regen' | 'heal' | 'power';

export type CardNumber = {
  key: `card.num.${Metric}`;
  from?: number;
  to: number;
  unit?: '%' | 's' | '/s';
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

const tenth = (n: number): number => Math.round(n * 10) / 10;

function passiveNumber(id: PassiveId, player: Player, next: number): CardNumber {
  const { perLevel } = PASSIVES[id];
  const current = player.passives[id];
  switch (id) {
    case 'jacket':
      return { key: 'card.num.guard', from: tenth(perLevel * current * 100), to: tenth(perLevel * next * 100), unit: '%' };
    case 'helmet':
      return { key: 'card.num.maxhp', from: tenth(player.maxHp), to: tenth(player.maxHp + perLevel) };
    case 'dawai':
      return { key: 'card.num.regen', from: tenth(perLevel * current), to: tenth(perLevel * next), unit: '/s' };
  }
}

const squadPower = (level: number): number => 100 + 25 * (level - 1);

function saathiNumbers(kind: SaathiKind, level: number): CardNumber[] {
  const { damage, cooldown, range, heal, shots } = SAATHI[kind];
  const power = squadPower(level);
  const rows: CardNumber[] = [{ key: 'card.num.damage', to: damage * power / 100 }];
  if (shots > 1) rows.push({ key: 'card.num.count', to: shots });
  rows.push(
    { key: 'card.num.wait', to: cooldown, unit: 's' },
    { key: 'card.num.range', to: range },
  );
  if (heal > 0) rows.push({ key: 'card.num.regen', to: heal * power / 100, unit: '/s' });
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
        textKey: `card.${choice.id}`, numbers: [passiveNumber(choice.id, world.p, choice.toLevel)],
      };
    case 'saathi':
      if (choice.add) return {
        icon: choice.add, nameKey: `card.name.saathi.${choice.add}`, tag: { kind: 'new' },
        textKey: `card.saathi.${choice.add}`, numbers: saathiNumbers(choice.add, world.saathiLevel),
      };
      return {
        icon: 'squad', nameKey: 'card.name.squad', tag: { kind: 'level', level: choice.toLevel },
        textKey: 'card.saathi.up', numbers: [{
          key: 'card.num.power', from: squadPower(world.saathiLevel), to: squadPower(choice.toLevel), unit: '%',
        }],
      };
    case 'heal':
      return {
        icon: 'heal', nameKey: 'card.name.heal', tag: { kind: 'heal' }, textKey: 'card.heal', numbers: [{
          key: 'card.num.heal', from: Math.round(world.p.hp), to: Math.round(Math.min(world.p.maxHp, world.p.hp + 25)),
        }],
      };
  }
}

export function numberLine(row: CardNumber, t: (key: string) => string): string {
  const before = row.from === undefined ? '' : `${numberText(row.from)} → `;
  return `${t(row.key)} ${before}${numberText(row.to)}${row.unit ?? ''}`;
}

export function keyCard(key: string, dev: boolean): 0 | 1 | 2 | null {
  if (!dev) return null;
  switch (key) {
    case '1': return 0;
    case '2': return 1;
    case '3': return 2;
    default: return null;
  }
}

export function cardSounds(before: World['status'], after: World['status']): 'levelup' | 'card' | null {
  if (before === 'playing' && after === 'choosing') return 'levelup';
  if (before === 'choosing' && after === 'playing') return 'card';
  return null;
}

export function cardPose(elapsedMs: number, index: number, chosen: number): { scale: number; dy: number; alpha: number } {
  if (chosen < 0 || !(elapsedMs > 0)) return { scale: 1, dy: 0, alpha: 1 };
  const progress = Math.min(elapsedMs / 120, 1);
  const eased = progress * (2 - progress);
  return index === chosen
    ? { scale: 1 + 0.06 * eased, dy: 0, alpha: 1 }
    : { scale: 1, dy: 22 * eased, alpha: 1 - progress };
}

// rollChoices pads only the tail with heals. Keep the prefix so input and replay indices agree.
export function choiceViews(world: World): CardView[] {
  const firstHeal = world.choices.findIndex(choice => choice.kind === 'heal');
  const end = firstHeal < 0 ? world.choices.length
    : Math.max(1, firstHeal + (world.p.hp < world.p.maxHp ? 1 : 0));
  return world.choices.slice(0, end).map(choice => describe(choice, world));
}
