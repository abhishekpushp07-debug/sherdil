import type { EnemyKind } from '../core/types.ts';
import type { Lang } from '../core/data/strings.ts';

export type Save = {
  v: 1;
  playerId: string | null;
  lang: Lang;
  blood: boolean; sound: boolean; music: boolean; vibrate: boolean;
  birthYear: number | null; adsPersonal: boolean;
  stars: Record<number, number>;
  best: Record<number, { seconds: number; kills: number }>;
  endlessBest: number;
  coins: number;
  totals: { runs: number; wins: number; kills: number; seconds: number; byKind: Record<EnemyKind, number> };
  owned: { uniforms: string[]; guns: string[]; helmets: string[] };
  wearing: { uniform: string; gun: string; helmet: string };
  medals: Record<string, string>;
  daily: { lastDay: string | null; streakDay: number; claims: number };
  seen: string[];
  cloudVersion: number;
  updatedAt: string;
};

export function newSave(): Save {
  return {
    v: 1, playerId: null, lang: 0, blood: true, sound: true, music: true, vibrate: true,
    birthYear: null, adsPersonal: false, stars: {}, best: {}, endlessBest: 0, coins: 0,
    totals: {
      runs: 0, wins: 0, kills: 0, seconds: 0,
      byKind: { sipahi: 0, tez: 0, bhaari: 0, bunker: 0, sniper: 0, top: 0, drone: 0, boss: 0 },
    },
    owned: { uniforms: ['default'], guns: ['default'], helmets: ['default'] },
    wearing: { uniform: 'default', gun: 'default', helmet: 'default' },
    medals: {}, daily: { lastDay: null, streakDay: 0, claims: 0 }, seen: [],
    // A new or migrated save has no recorded write yet.
    cloudVersion: 0, updatedAt: '1970-01-01T00:00:00.000Z',
  };
}
