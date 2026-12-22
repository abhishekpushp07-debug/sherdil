// Everything the soldier can carry: 7 weapons, 3 passives, 4 saathi.
import { must } from '../geom.ts';
import type { Count, Pierce, PassiveDef, PassiveId, SaathiDef, SaathiKind, WeaponDef, WeaponId, WeaponLevel } from '../types.ts';

export const DT = 1 / 30;
export const VIEW = { w: 720, h: 1280 } as const;
export const PLAYER = { r: 14, speed: 150, hp: 100, magnet: 95, grab: 22 } as const;
export const MAX_WEAPON_LEVEL = 8;
export const MAX_WEAPON_SLOTS = 4;
export const MAX_SAATHI_LEVEL = 5;
export const BLADE_R = 18;

type Pair = readonly [number, number];
const ramp = (p: Pair, i: number, digits: number): number => {
  const k = 10 ** digits;
  return Math.round((p[0] + (p[1] - p[0]) * (i / (MAX_WEAPON_LEVEL - 1))) * k) / k;
};
const counts: readonly Count[] = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14];
const piercing: readonly Pierce[] = [0, 1, 2, 3, 99];
/** Eight levels from level-1 and level-8 values. Printed in full in the Game Bible. */
function levels(damage: Pair, cooldown: Pair, count: Pair, area: Pair, pierce: Pair): WeaponLevel[] {
  return Array.from({ length: MAX_WEAPON_LEVEL }, (_, i) => {
    const shots = ramp(count, i, 0);
    const hits = ramp(pierce, i, 0);
    return {
      damage: ramp(damage, i, 0), cooldown: ramp(cooldown, i, 2),
      count: must(counts.find(n => n === shots), `weapon count ${shots} at level ${i + 1}`),
      area: ramp(area, i, 0),
      pierce: must(piercing.find(n => n === hits), `pierce value ${hits} at level ${i + 1}`),
    };
  });
}

export const WEAPON_IDS: readonly WeaponId[] = ['insas', 'lmg', 'sniper', 'grenade', 'mortar', 'bofors', 'bayonet'];

export const WEAPONS: Record<WeaponId, WeaponDef> = {
  insas: { id: 'insas', name: 'INSAS', pattern: 'aimed', range: 400, speed: 640, fuse: 0, levels: levels([9, 24], [0.42, 0.2], [1, 3], [0, 0], [0, 3]) },
  lmg: { id: 'lmg', name: 'LMG', pattern: 'radial', range: 300, speed: 470, fuse: 0, levels: levels([6, 15], [1.5, 0.85], [5, 14], [0, 0], [0, 2]) },
  sniper: { id: 'sniper', name: 'Sniper', pattern: 'rail', range: 640, speed: 0, fuse: 0, levels: levels([48, 170], [2.4, 1.3], [1, 3], [0, 0], [99, 99]) },
  grenade: { id: 'grenade', name: 'Grenade', pattern: 'lob', range: 340, speed: 0, fuse: 0.55, levels: levels([26, 84], [2.5, 1.5], [1, 3], [72, 112], [0, 0]) },
  mortar: { id: 'mortar', name: 'Mortar', pattern: 'sky', range: 540, speed: 0, fuse: 0.9, levels: levels([40, 125], [3.8, 2.4], [1, 4], [86, 126], [0, 0]) },
  bofors: { id: 'bofors', name: 'Bofors Top', pattern: 'barrage', range: 760, speed: 0, fuse: 1.6, levels: levels([95, 250], [21, 12.5], [6, 14], [120, 160], [0, 0]) },
  bayonet: { id: 'bayonet', name: 'Bayonet Ghera', pattern: 'orbit', range: 0, speed: 3.2, fuse: 0, levels: levels([8, 24], [0.34, 0.24], [2, 6], [58, 88], [0, 0]) },
};

export const PASSIVE_IDS: readonly PassiveId[] = ['jacket', 'helmet', 'dawai'];
export const PASSIVES: Record<PassiveId, PassiveDef> = {
  jacket: { id: 'jacket', name: 'Bulletproof Jacket', perLevel: 0.08, maxLevel: 5 }, // damage taken x (1 - 0.08*level)
  helmet: { id: 'helmet', name: 'Helmet', perLevel: 20, maxLevel: 5 },               // +20 max HP per level
  dawai: { id: 'dawai', name: 'Dawai', perLevel: 0.4, maxLevel: 5 },                 // +0.4 HP per second per level
};

export const SAATHI_ORDER: readonly SaathiKind[] = ['rifle', 'marksman', 'gunner', 'medic'];
export const SAATHI: Record<SaathiKind, SaathiDef> = {
  rifle: { kind: 'rifle', name: 'Rifleman Saathi', damage: 10, cooldown: 0.45, range: 360, shots: 1, heal: 0 },
  marksman: { kind: 'marksman', name: 'Sniper Saathi', damage: 60, cooldown: 2.2, range: 580, shots: 1, heal: 0 },
  gunner: { kind: 'gunner', name: 'LMG Saathi', damage: 7, cooldown: 0.7, range: 320, shots: 3, heal: 0 },
  medic: { kind: 'medic', name: 'Medic Saathi', damage: 6, cooldown: 0.9, range: 300, shots: 1, heal: 1.2 },
};
/** Where each saathi walks, relative to the soldier. */
export const SAATHI_SPEED = 220;
export const SAATHI_SLOTS = [{ x: -36, y: 30 }, { x: 36, y: 30 }, { x: -62, y: -8 }, { x: 62, y: -8 }] as const;

/** Josh (XP) needed to go from `level` to `level + 1`. */
export const joshNeed = (level: number): number => Math.round(4 + 2.2 * level + 0.28 * level * level);

/** Timed power-ups, in seconds / multipliers. */
export const POWERS = {
  gussa: { seconds: 10, rate: 2, damage: 2 },
  goli: { seconds: 6, rate: 1.5 },
  roshni: { seconds: 12, slow: 6 },
  tiranga: { seconds: 12, speed: 1.15, saathiRate: 1.5 },
  hawai: { blasts: 9, spacing: 120, radius: 120, damage: 220, fuse: 0.7 },
  dawai: { heal: 30 },
} as const;
