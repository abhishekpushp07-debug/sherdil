import type { Cal } from './index.ts';

export type WeaponId2 =
  | 'khukri' | 'pistol' | 'smg' | 'shotgun' | 'insas' | 'ak'
  | 'carbine' | 'lmg' | 'dmr' | 'sniper' | 'ubgl' | 'rocket';

export type FireMode2 = 'single' | 'burst' | 'auto';

type WeaponBalance2 = Readonly<{
  cls: 'melee' | 'pistol' | 'smg' | 'shotgun' | 'rifle' | 'lmg' | 'dmr' | 'sniper' | 'launcher';
  cal: Cal | null;
  mag: number;
  dmg: number;
  rpm: number;
  burst: readonly [number, number];
  acc: number;
  r_opt: number;
  r_max: number;
  settle: number;
  reload: number;
  bloom: number;
  recover: number;
  move: number;
  fire_at: number;
  noise: number;
  weight: number;
  head: number;
  pen: number;
  tier: 'aam' | 'achha' | 'durlabh' | 'khaas';
  slots: readonly ('muzzle' | 'sight' | 'mag' | 'grip' | 'under' | 'bipod')[];
  modes: readonly FireMode2[];
  sight: 'iron' | 'x2' | 'x4';
}>;

export const WEAPONS2: Readonly<Record<WeaponId2, WeaponBalance2>> = {
  khukri: {
    cls: 'melee', cal: null, mag: 0, dmg: 60, rpm: 0, burst: [1, 0.5],
    acc: 1, r_opt: 1.6, r_max: 1.6, settle: 0, reload: 0, bloom: 0, recover: 0,
    move: 1, fire_at: 1, noise: 2, weight: 4, head: 0, pen: 0, tier: 'aam',
    slots: [], modes: [], sight: 'iron',
  },
  pistol: {
    cls: 'pistol', cal: '9mm', mag: 13, dmg: 24, rpm: 300, burst: [1, 0.2],
    acc: 0.7, r_opt: 12, r_max: 30, settle: 0.2, reload: 1.6, bloom: 0.05, recover: 1.2,
    move: 0.85, fire_at: 0.4, noise: 45, weight: 8, head: 0.1, pen: 0, tier: 'aam',
    slots: ['muzzle', 'mag'], modes: ['single'], sight: 'iron',
  },
  smg: {
    cls: 'smg', cal: '9mm', mag: 34, dmg: 21, rpm: 800, burst: [6, 0.2],
    acc: 0.66, r_opt: 15, r_max: 40, settle: 0.22, reload: 2.1, bloom: 0.035, recover: 1.6,
    move: 0.9, fire_at: 0.35, noise: 55, weight: 16, head: 0.08, pen: 0, tier: 'aam',
    slots: ['muzzle', 'sight', 'mag'], modes: ['auto', 'single'], sight: 'iron',
  },
  shotgun: {
    cls: 'shotgun', cal: '12b', mag: 5, dmg: 145, rpm: 75, burst: [1, 0.8],
    acc: 0.92, r_opt: 6, r_max: 16, settle: 0.25, reload: 0.55, bloom: 0, recover: 1,
    move: 0.9, fire_at: 0.45, noise: 75, weight: 20, head: 0, pen: 0, tier: 'achha',
    slots: ['muzzle', 'mag'], modes: ['single'], sight: 'iron',
  },
  insas: {
    cls: 'rifle', cal: '5.56', mag: 20, dmg: 27, rpm: 650, burst: [3, 0.35],
    acc: 0.74, r_opt: 45, r_max: 110, settle: 0.35, reload: 2.4, bloom: 0.03, recover: 1.1,
    move: 0.7, fire_at: 0.4, noise: 80, weight: 26, head: 0.1, pen: 1, tier: 'aam',
    slots: ['muzzle', 'sight', 'mag', 'grip', 'under'], modes: ['burst', 'single'], sight: 'iron',
  },
  ak: {
    cls: 'rifle', cal: '7.62', mag: 30, dmg: 34, rpm: 600, burst: [3, 0.4],
    acc: 0.66, r_opt: 35, r_max: 95, settle: 0.38, reload: 2.6, bloom: 0.045, recover: 0.9,
    move: 0.65, fire_at: 0.38, noise: 85, weight: 28, head: 0.1, pen: 2, tier: 'aam',
    slots: ['muzzle', 'sight', 'mag', 'under'], modes: ['auto', 'single'], sight: 'iron',
  },
  carbine: {
    cls: 'rifle', cal: '5.56', mag: 30, dmg: 25, rpm: 780, burst: [4, 0.3],
    acc: 0.72, r_opt: 35, r_max: 90, settle: 0.26, reload: 2, bloom: 0.03, recover: 1.3,
    move: 0.8, fire_at: 0.38, noise: 78, weight: 22, head: 0.1, pen: 1, tier: 'durlabh',
    slots: ['muzzle', 'sight', 'mag', 'grip'], modes: ['auto', 'burst', 'single'], sight: 'iron',
  },
  lmg: {
    cls: 'lmg', cal: '7.62', mag: 100, dmg: 33, rpm: 650, burst: [8, 0.5],
    acc: 0.6, r_opt: 50, r_max: 130, settle: 0.6, reload: 6, bloom: 0.02, recover: 0.7,
    move: 0.45, fire_at: 0.3, noise: 95, weight: 55, head: 0.06, pen: 2, tier: 'durlabh',
    slots: ['sight', 'bipod'], modes: ['auto'], sight: 'iron',
  },
  dmr: {
    cls: 'dmr', cal: '7.62', mag: 10, dmg: 82, rpm: 110, burst: [1, 0.55],
    acc: 0.82, r_opt: 90, r_max: 200, settle: 0.75, reload: 2.8, bloom: 0.08, recover: 0.9,
    move: 0.5, fire_at: 0.55, noise: 90, weight: 34, head: 0.2, pen: 2, tier: 'durlabh',
    slots: ['muzzle', 'sight', 'mag'], modes: ['single'], sight: 'x2',
  },
  sniper: {
    cls: 'sniper', cal: '.338', mag: 5, dmg: 220, rpm: 32, burst: [1, 1.8],
    acc: 0.9, r_opt: 160, r_max: 320, settle: 1.6, reload: 0.9, bloom: 0, recover: 1,
    move: 0.3, fire_at: 0.7, noise: 110, weight: 42, head: 0.35, pen: 3, tier: 'khaas',
    slots: ['muzzle', 'sight', 'bipod'], modes: ['single'], sight: 'x4',
  },
  ubgl: {
    cls: 'launcher', cal: '40mm', mag: 1, dmg: 120, rpm: 0, burst: [1, 0],
    acc: 1, r_opt: 60, r_max: 150, settle: 0.5, reload: 2.8, bloom: 0, recover: 1,
    move: 0.6, fire_at: 1, noise: 100, weight: 14, head: 0, pen: 0, tier: 'durlabh',
    slots: [], modes: ['single'], sight: 'iron',
  },
  rocket: {
    cls: 'launcher', cal: '84mm', mag: 1, dmg: 400, rpm: 0, burst: [1, 0],
    acc: 1, r_opt: 120, r_max: 300, settle: 0.9, reload: 4.5, bloom: 0, recover: 1,
    move: 0.3, fire_at: 1, noise: 140, weight: 60, head: 0, pen: 3, tier: 'khaas',
    slots: [], modes: ['single'], sight: 'x2',
  },
};

export const WEAPON_BELT2 = {
  khukri: false,
  pistol: false,
  smg: false,
  shotgun: false,
  insas: false,
  ak: false,
  carbine: false,
  lmg: true,
  dmr: false,
  sniper: false,
  ubgl: false,
  rocket: false,
} as const satisfies Record<WeaponId2, boolean>;

export const WEAPON_PER_ROUND2 = {
  khukri: false,
  pistol: false,
  smg: false,
  shotgun: true,
  insas: false,
  ak: false,
  carbine: false,
  lmg: false,
  dmr: false,
  sniper: true,
  ubgl: false,
  rocket: false,
} as const satisfies Record<WeaponId2, boolean>;

export const WEAPON_CHAMBER2 = {
  khukri: false,
  pistol: true,
  smg: true,
  shotgun: false,
  insas: true,
  ak: true,
  carbine: true,
  lmg: false,
  dmr: true,
  sniper: false,
  ubgl: false,
  rocket: false,
} as const satisfies Record<WeaponId2, boolean>;

export function defaultFireMode2(id: WeaponId2): FireMode2 | null {
  const weapon = WEAPONS2[id];
  if (weapon.cls === 'melee') return null;
  return weapon.burst[0] > 1 ? 'burst' : 'single';
}

const fireModeOrder: readonly FireMode2[] = ['single', 'burst', 'auto'];

export function fireModes2(id: WeaponId2): FireMode2[] {
  const { modes } = WEAPONS2[id];
  const defaultMode = defaultFireMode2(id);
  return fireModeOrder.filter((mode) => mode === defaultMode || modes.includes(mode));
}
