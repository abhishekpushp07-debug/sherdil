// node tools/bench-squad.ts
import { SAATHI_ORDER, SAATHI_SLOTS } from '../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../src/core/data/missions.ts';
import { spawn } from '../src/core/foes.ts';
import { createWorld, step } from '../src/core/sim.ts';
import type { World } from '../src/core/types.ts';

const enemies = 120, ticks = 900;
const mission = { ...missionById(20), maxAlive: enemies };
const left = { mx: -1, my: 0, pick: 0 }, right = { ...left, mx: 1 };

function field(squad: boolean): World {
  // Keep the solo player from recruiting helpers on a level-up.
  const w = createWorld(mission, 1999, { ...expectedLoadout(20), saathi: squad ? SAATHI_ORDER : [] });
  if (squad) for (const [i, kind] of SAATHI_ORDER.entries()) {
    const slot = SAATHI_SLOTS[i]!;
    w.saathi.push({ kind, pos: { x: w.p.pos.x + slot.x, y: w.p.pos.y + slot.y }, cd: 0 });
  }
  return w;
}

function prepare(w: World, count: number): void {
  if (w.status === 'choosing') step(w, left);
  w.p.hp = w.p.maxHp;
  // Keep the existing defenders. Replace casualties with nearby attackers.
  while (w.enemies.length < enemies) {
    const i = w.nextId % enemies;
    const x = w.p.pos.x + ((i % 12) - 5.5) * 48;
    const y = w.p.pos.y - (1 + Math.floor(i / 12)) * 56;
    spawn(w, i % 4 ? 'sipahi' : 'tez', { x, y }, 0, false);
  }
  if (w.status !== 'playing' || w.enemies.length !== enemies || w.saathi.length !== count) {
    throw new Error('Squad benchmark lost its input load at tick ' + w.tick);
  }
}

function ruleTime(w: World, count: number): number {
  prepare(w, count);
  const tick = w.tick;
  const input = (tick + 30) % 120 < 60 ? left : right;
  const start = performance.now();
  step(w, input);
  const elapsed = performance.now() - start;
  if (w.tick !== tick + 1) throw new Error('Simulation did not advance');
  return elapsed;
}

// Alternate the order within each pair. Include every recorded wall-clock sample.
function rules(samples: number) {
  const solo = field(false), squad = field(true);
  let alone = 0, together = 0;
  for (let i = 0; i < samples; i++) {
    if (i % 2 === 0) alone += ruleTime(solo, 0);
    together += ruleTime(squad, 4);
    if (i % 2 === 1) alone += ruleTime(solo, 0);
  }
  return { alone: alone / samples, together: together / samples };
}

rules(60);
const sim = rules(ticks);
console.log(`Rules (mission 20, ${enemies} enemies, ${ticks} ticks each): 0 saathi ${sim.alone.toFixed(3)} ms/tick, 4 saathi ${sim.together.toFixed(3)} ms/tick`);
if (sim.together > 2) process.exitCode = 1;
