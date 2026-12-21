// The eight kinds of dushman. Numbers are for mission scale 1.0.
import type { EnemyDef, EnemyKind } from '../types.ts';

export const ENEMY_KINDS: readonly EnemyKind[] = ['sipahi', 'tez', 'bhaari', 'bunker', 'sniper', 'top', 'drone', 'boss'];

export const ENEMIES: Record<EnemyKind, EnemyDef> = {
  sipahi: { kind: 'sipahi', name: 'Aam Sipahi', hp: 12, speed: 62, radius: 12, touch: 8, xp: 1, attack: { kind: 'contact' } },
  tez: { kind: 'tez', name: 'Tez Wala', hp: 7, speed: 118, radius: 10, touch: 6, xp: 1, attack: { kind: 'contact' } },
  bhaari: { kind: 'bhaari', name: 'Bhaari Wala', hp: 70, speed: 40, radius: 17, touch: 16, xp: 5, attack: { kind: 'contact' } },
  bunker: {
    kind: 'bunker', name: 'Bunker Wala', hp: 800, speed: 0, radius: 30, touch: 0, xp: 20,
    attack: { kind: 'mg', range: 430, arc: 0.87, burst: 4, damage: 5, cooldown: 1.6, frontArmor: 0.1 },
  },
  sniper: {
    kind: 'sniper', name: 'Sniper Wala', hp: 22, speed: 55, radius: 11, touch: 0, xp: 4,
    attack: { kind: 'snipe', range: 560, keep: 380, aim: 1.4, damage: 22, cooldown: 3 },
  },
  top: {
    kind: 'top', name: 'Top Wala', hp: 40, speed: 30, radius: 14, touch: 0, xp: 6,
    attack: { kind: 'shell', range: 640, keep: 520, fuse: 1.5, radius: 70, damage: 20, cooldown: 4.5 },
  },
  drone: {
    kind: 'drone', name: 'Drone', hp: 9, speed: 125, radius: 9, touch: 0, xp: 2,
    attack: { kind: 'dive', trigger: 64, fuse: 0.8, radius: 64, damage: 16 },
  },
  boss: {
    kind: 'boss', name: 'Boss Commander', hp: 9000, speed: 34, radius: 30, touch: 25, xp: 0,
    attack: { kind: 'boss', burst: 3, burstDamage: 7, burstCooldown: 2.6, summonEvery: 6, summonCount: 4, shellEvery: 5, shellDamage: 24 },
  },
};

/** Every wave starts at 40% of its spawn rate and reaches full rate after this many seconds. */
export const WARMUP_SECONDS = 40;
/** On a hold mission a marching enemy turns on the soldier inside this distance. */
export const MARCH_AGGRO = 120;

/** True for kinds that walk into the soldier to hurt him. */
export const isContact = (k: EnemyKind): boolean => ENEMIES[k].attack.kind === 'contact' || k === 'boss';
/** True for things that block movement and stop enemy bullets. */
export const SOLID = { rock: true, post: true, truck: true, sandbag: true, wire: false, ice: false } as const;
export const COVER = { rock: 1, post: 1, truck: 1, sandbag: 0.5, wire: 0, ice: 0 } as const;
