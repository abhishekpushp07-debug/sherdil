import { DT, WEAPON_IDS } from '../src/core/data/arsenal.ts';
import { createWorld, step } from '../src/core/sim.ts';
import type { MissionDef, Placed, WeaponId, World } from '../src/core/types.ts';

const start = { x: 500, y: 500 };
const range: MissionDef = {
  id: 0, key: 'range', name: 'Practice range', part: 1,
  size: { w: 1000, h: 1000 }, start,
  objective: { kind: 'survive', seconds: Infinity },
  modifiers: { night: null, shelling: null, blizzard: null, rockfall: null, march: false },
  placed: [70, 220, 320].map((distance): Placed => ({
    kind: 'sipahi', pos: { x: start.x + distance, y: start.y }, facing: Math.PI, target: false,
  })),
  waves: [], obstacles: [], boxes: [], drops: [], radio: [],
  scale: { hp: 1, dmg: 1, growth: 0 }, maxAlive: 3,
  par: { seconds: 0, kills: 0, hpLoss: 0 }, reward: { kind: 'coins', amount: 0 }, coins: 0,
};

export function makeRange(): World {
  const w = createWorld(range, 1999, { weapons: ['insas'], passives: [], saathi: [] });
  for (const dummy of w.enemies) {
    dummy.fixed = true;
    dummy.hp = dummy.maxHp = 1_000_000;
  }
  return w;
}

function pinDummies(w: World): void {
  for (let i = 0; i < w.enemies.length; i++) {
    const dummy = w.enemies[i]!;
    const { pos } = range.placed[i]!;
    dummy.pos.x = pos.x;
    dummy.pos.y = pos.y;
  }
}

export function tickRange(w: World): void {
  pinDummies(w);
  for (const dummy of w.enemies) dummy.hp = dummy.maxHp;
  w.p.hp = w.p.maxHp;
  w.p.xp = 0;
  step(w, { mx: 0, my: 0, pick: -1 });
  // Restore the marks after the normal enemy movement, keeping the damage recorded by step.
  pinDummies(w);
}

export function measureWeapon(weapon: WeaponId, level: number): number {
  const w = makeRange();
  for (const id of WEAPON_IDS) w.p.weapons[id] = 0;
  w.p.weapons[weapon] = level;

  const seconds = 60;
  const ticks = Math.round(seconds / DT);
  for (let tick = 0; tick < ticks; tick++) tickRange(w);
  return w.stats.damageDealt / seconds;
}
