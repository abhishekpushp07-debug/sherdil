import type { Weather2 } from '../types.ts';

export const DT2 = 1 / 30;
export const SOLDIER_RADIUS = 0.35;
export const MAX_MOVE_STEP2 = 0.1;
export const STILL_DISTANCE2 = 0.001;
export const CROUCH_TICKS2 = Math.ceil(0.25 / DT2);
export const PRONE_TICKS2 = Math.ceil(0.6 / DT2);
export const CLIMB_COST2 = 6;
export const EXHAUSTION_TICKS2 = Math.ceil(1.5 / DT2);
export const STAMINA_WEIGHT2 = { loadThreshold: 0.8, multiplier: 1.25 } as const;
export const STICK2 = { walk: 0.15, run: 0.65, full: 0.95, doublePushTicks: 9 } as const;

export const PLAYER2 = {
  hp: 100,
  walk: 2.2,
  run: 4.2,
  sprint: 6.0,
  crouch: 1.3,
  prone: 0.6,
  stamina: 100,
  sprint_cost: 12,
  roll_cost: 35,
  refill: 14,
  roll: [3.5, 0.5, 0.7],
  swap: [0.4, 0.9],
} as const;

export const NOISE2 = { walk: 6, run: 14, sprint: 20, crouch: 2.5, prone: 1 } as const;

export const SURFACE_NOISE = { ground: 1, snow: 1.2, wood: 1.5, grass: 0.8 } as const;

export const STRIDE2 = { walk: 0.75, run: 1.2, sprint: 1.6, crouch: 0.6, prone: 0.4 } as const;

export const STANCE2 = {
  stand: { speed: PLAYER2.run, noise: NOISE2.run, sight: 1, accuracy: 1, noticeTime: 1 },
  crouch: { speed: PLAYER2.crouch, noise: NOISE2.crouch, sight: 0.75, accuracy: 1.15, noticeTime: 2 },
  prone: { speed: PLAYER2.prone, noise: NOISE2.prone, sight: 0.5, accuracy: 1.3, noticeTime: 4 },
} as const;

export const FOE_HP = {
  pehredar: 80,
  bandookchi: 100,
  dhaava: 90,
  golabaaz: 100,
  machinegun: 130,
  nishanchi: 80,
  dhaalwala: 120,
  radiowala: 90,
  topwala: 90,
  dronewala: 80,
  sardar: 110,
  bhaari: 420,
} as const;

type Eyes = { sight: number; cone: number };

export const FOE_EYES = {
  pehredar: { sight: 35, cone: 100 },
  bandookchi: { sight: 45, cone: 110 },
  dhaava: { sight: 40, cone: 120 },
  golabaaz: { sight: 45, cone: 110 },
  machinegun: { sight: 60, cone: 70 },
  nishanchi: { sight: 220, cone: 40 },
  dhaalwala: { sight: 40, cone: 100 },
  radiowala: { sight: 45, cone: 110 },
  topwala: { sight: 50, cone: 120 },
  dronewala: { sight: 45, cone: 110 },
  sardar: { sight: 50, cone: 120 },
  bhaari: { sight: 45, cone: 100 },
} as const satisfies Record<keyof typeof FOE_HP, Eyes>;

export const SOLDIER_EYES = { sight: 340, cone: 360 } as const satisfies Eyes;

export const WEATHER2 = {
  clear: 1, dusk: 0.8, night: 0.5, fog: 0.6, blizzard: 0.4, storm: 0.4,
} as const satisfies Record<Weather2, number>;
export const LAMP_SIGHT_RADIUS = 10;

export type CoverHeight = 'low' | 'high' | 'wall';
export type CoverMaterial = 'wood' | 'tin' | 'sandbag' | 'stone' | 'ice' | 'earth' | 'thinwall' | 'steel';

export const COVER_HEIGHT = { low: 1, high: 2.2, wall: 3 } as const satisfies Record<CoverHeight, number>;
export const TARGET_COVER_DISTANCE = 1.5;
export const TARGET_COVER_RISE = 3;
export const COVER_CELL_SIZE = 10;
export const HEIGHT_EDGE = { metres: TARGET_COVER_RISE, factor: 1.15 } as const;
export const EYE_HEIGHT = { stand: 1.6, crouch: 1, prone: 0.3 } as const;

/** Eye height in metres above the ground beneath the actor. */
export function eyeOf({ stance }: { stance: keyof typeof EYE_HEIGHT }): number {
  return EYE_HEIGHT[stance];
}

export const COVER_KINDS = {
  sandbag_wall: { height: 'low', material: 'sandbag', hp: 0 },
  stone_wall_low: { height: 'low', material: 'stone', hp: 0 },
  stone_wall_high: { height: 'high', material: 'stone', hp: 0 },
  boulder: { height: 'high', material: 'stone', hp: 0 },
  rock: { height: 'low', material: 'stone', hp: 0 },
  log_pile: { height: 'low', material: 'wood', hp: 200 },
  crate: { height: 'low', material: 'wood', hp: 120 },
  fence: { height: 'low', material: 'wood', hp: 80 },
  tin_sheet: { height: 'high', material: 'tin', hp: 100 },
  hut_wall: { height: 'wall', material: 'thinwall', hp: 250 },
  brick_wall: { height: 'wall', material: 'stone', hp: 0 },
  tree: { height: 'high', material: 'wood', hp: 0 },
  wreck: { height: 'high', material: 'steel', hp: 0 },
  ice_block: { height: 'low', material: 'ice', hp: 150 },
  berm: { height: 'low', material: 'earth', hp: 0 },
} as const satisfies Record<string, { height: CoverHeight; material: CoverMaterial; hp: number }>;

export type CoverKind = keyof typeof COVER_KINDS;

// The base game classes end at 3. The later ammunition bonus adds one class.
export const MAX_PEN_CLASS = 4;
export const COVER_PENETRATION_SCALE = 0.5;
export const MATERIAL_CLASS = {
  wood: 1,
  tin: 1,
  ice: 1,
  thinwall: 2,
  steel: 3,
  sandbag: 9,
  stone: 9,
  earth: 9,
} as const satisfies Record<CoverMaterial, number>;

export const AIM_RANGE2 = { tail: 0.35, cutoffExtension: 0.15 } as const;
export const AIM_CHANCE2 = { min: 0.02, max: 0.95 } as const;
export const SIGHT_LIMIT = { iron: 80, reddot: 80, x2: 140, x4: 220, x8: 320, binoculars: 300 } as const;
export const TARGET_BAND_METRES = 5;
export const BLOOM2 = { cap: 0.6, delayIntervals: 1.5 } as const;
export const MISS_RADIUS = { min: 0.5, max: 2 } as const;
export const AIM_RUN_FACTOR2 = 0.5;
export const AIM_TARGET2 = {
  exposed: 1,
  crossing: 0.8,
  prone: 0.7,
  peeking: 0.5,
  crossSpeed: 1,
  crossSlope: 1, // tan(45 degrees), exactly at the crossing boundary.
  shieldHalfAngle: Math.PI / 3,
} as const;
export const TAPPED_HIDDEN_TICKS = Math.ceil(2 / DT2);

export const CALIBRES = {
  '9mm': { weight: 0.3, carry: 120 },
  '5.56': { weight: 0.5, carry: 150 },
  '7.62': { weight: 0.6, carry: 150 },
  '12b': { weight: 1.2, carry: 30 },
  '.338': { weight: 1.5, carry: 20 },
  '40mm': { weight: 8, carry: 4 },
  '84mm': { weight: 20, carry: 2 },
} as const satisfies Record<string, { weight: number; carry: number }>;

export type Cal = keyof typeof CALIBRES;

export const STARTING_AMMO2 = {
  '9mm': 26,
  '5.56': 90,
  '7.62': 0,
  '12b': 0,
  '.338': 0,
  '40mm': 0,
  '84mm': 0,
} as const satisfies Record<Cal, number>;

export const BASE_CARRY_CAPACITY2 = 75;
export const HEAVY_WEAPON_WEIGHT2 = 34;
export const RELOAD_STAGE2 = { mid: 0.3, end: 0.8 } as const;
export const LOW_MAG_FRACTION2 = 0.25;
export const TAKE_DISTANCE2 = 2;
