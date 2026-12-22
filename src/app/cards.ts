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

export function describe(choice: Choice, _world: World): CardView {
  switch (choice.kind) {
    case 'weapon':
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
