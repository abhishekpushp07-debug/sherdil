// node tools/export.ts -> design/data.json (every design number, and the reference runs) and test/golden.json (fingerprints).
// Takes about two minutes: it plays every mission on ten seeds. Run it only after a rule or a mission number changed on purpose.
import { mkdirSync, writeFileSync } from 'node:fs';
import { botInput } from '../src/core/bot.ts';
import * as A from '../src/core/data/arsenal.ts';
import { ENEMIES, ENEMY_KINDS, MARCH_AGGRO, WARMUP_SECONDS } from '../src/core/data/enemies.ts';
import { ENDLESS, MISSIONS, STAR_UNLOCKS, expectedLoadout } from '../src/core/data/missions.ts';
import { STRINGS } from '../src/core/data/strings.ts';
import { fingerprint, runMission } from '../src/core/run.ts';
import { createWorld, step } from '../src/core/sim.ts';
import type { Choice, EnemyKind } from '../src/core/types.ts';

const SEEDS = 10;
const runs: Record<number, unknown> = {};
const golden: Record<number, string> = {};
for (const m of [...MISSIONS, ENDLESS]) {
  const results = Array.from({ length: SEEDS }, (_, i) => runMission(m.id, 1999 + i).result);
  // one detailed run on seed 1999
  const w = createWorld(m, 1999, expectedLoadout(m.id));
  const buckets: Record<string, number>[] = [];
  const picks: { t: number; choice: Choice; offered: Choice[] }[] = [];
  const samples: { t: number; hp: number; level: number; kills: number; alive: number }[] = [];
  let lastId = w.nextId - 1;
  while (w.status === 'playing' || w.status === 'choosing') {
    const input = botInput(w);
    if (w.status === 'choosing') picks.push({ t: Math.round(w.tick * A.DT), choice: w.choices[input.pick]!, offered: [...w.choices] });
    step(w, input);
    for (const e of w.enemies) if (e.id > lastId) { const b = Math.floor((w.tick * A.DT) / 10); (buckets[b] ??= {})[e.kind] = ((buckets[b] ??= {})[e.kind] ?? 0) + 1; }
    lastId = w.nextId - 1;
    if (w.status === 'playing' && w.tick % 150 === 0) samples.push({ t: Math.round(w.tick * A.DT), hp: Math.round(w.p.hp), level: w.p.level, kills: w.stats.kills, alive: w.enemies.length });
  }
  if (m.id <= 20) golden[m.id] = fingerprint(w);
  runs[m.id] = {
    results, samples, picks, buckets: Array.from(buckets, (b) => b ?? {}), hurtBy: w.stats.hurtBy, byKind: w.stats.byKind,
    fingerprint: fingerprint(w), loadout: expectedLoadout(m.id), finalWeapons: w.p.weapons, finalPassives: w.p.passives, saathi: w.saathi.map((s) => s.kind), saathiLevel: w.saathiLevel,
  };
  console.log(m.id, m.name, results.filter((r) => r.won).length + '/' + SEEDS);
}
const hpAt = (k: EnemyKind, growth: number, minute: number): number => Math.round(ENEMIES[k].hp * (1 + growth * minute));
const data = {
  constants: { DT: A.DT, VIEW: A.VIEW, PLAYER: A.PLAYER, MAX_WEAPON_LEVEL: A.MAX_WEAPON_LEVEL, MAX_WEAPON_SLOTS: A.MAX_WEAPON_SLOTS, MAX_SAATHI_LEVEL: A.MAX_SAATHI_LEVEL, BLADE_R: A.BLADE_R, WARMUP_SECONDS, MARCH_AGGRO, POWERS: A.POWERS, SAATHI_SLOTS: A.SAATHI_SLOTS },
  weapons: A.WEAPON_IDS.map((id) => A.WEAPONS[id]), passives: A.PASSIVE_IDS.map((id) => A.PASSIVES[id]), saathi: A.SAATHI_ORDER.map((k) => A.SAATHI[k]),
  enemies: ENEMY_KINDS.map((k) => ENEMIES[k]), joshNeed: Array.from({ length: 40 }, (_, i) => A.joshNeed(i + 1)),
  starUnlocks: STAR_UNLOCKS, missions: MISSIONS, endless: ENDLESS, strings: STRINGS, runs,
  hpTable: MISSIONS.map((m) => ({ id: m.id, rows: ENEMY_KINDS.filter((k) => k !== 'boss' && k !== 'bunker').map((k) => ({ kind: k, hp: [0, 1, 2, 3, 4, 5, 6].map((min) => hpAt(k, m.scale.growth, min)) })) })),
};
mkdirSync('out', { recursive: true });
writeFileSync('out/data.json', JSON.stringify(data));
writeFileSync('design/data.json', JSON.stringify(data));   // the committed copy that tests and tools read
writeFileSync('test/golden.json', JSON.stringify(golden, null, 1));
console.log('out/data.json', Math.round(JSON.stringify(data).length / 1024), 'KB');
